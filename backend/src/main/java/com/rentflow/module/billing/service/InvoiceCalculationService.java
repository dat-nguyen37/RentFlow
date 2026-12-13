package com.rentflow.module.billing.service;

import com.rentflow.common.exception.BusinessException;
import com.rentflow.common.exception.ErrorCode;
import com.rentflow.common.port.PresignedUploadPort;
import com.rentflow.config.MinioProperties;
import com.rentflow.module.auth.domain.User;
import com.rentflow.module.auth.repository.UserRepository;
import com.rentflow.module.billing.domain.Invoice;
import com.rentflow.module.billing.domain.InvoiceItem;
import com.rentflow.module.billing.domain.InvoiceItemType;
import com.rentflow.module.billing.domain.InvoiceStatus;
import com.rentflow.module.billing.domain.MeterReading;
import com.rentflow.module.billing.dto.AddInvoiceAdjustmentRequest;
import com.rentflow.module.billing.dto.GenerateBatchInvoicesRequest;
import com.rentflow.module.billing.dto.InvoiceItemResponse;
import com.rentflow.module.billing.dto.InvoiceResponse;
import com.rentflow.module.billing.repository.InvoiceItemRepository;
import com.rentflow.module.billing.repository.InvoiceRepository;
import com.rentflow.module.billing.repository.MeterReadingRepository;
import com.rentflow.module.billing.strategy.FeeCalculationContext;
import com.rentflow.module.billing.strategy.FeeCalculationResult;
import com.rentflow.module.billing.strategy.ServiceFeeCalculatorFactory;
import com.rentflow.module.building.domain.Building;
import com.rentflow.module.building.domain.PricingModel;
import com.rentflow.module.building.domain.Room;
import com.rentflow.module.building.domain.ServiceConfig;
import com.rentflow.module.building.domain.ServiceType;
import com.rentflow.module.building.repository.BuildingRepository;
import com.rentflow.module.building.repository.RoomRepository;
import com.rentflow.module.building.repository.ServiceConfigRepository;
import com.rentflow.module.building.service.BuildingAccessService;
import com.rentflow.module.contract.domain.Contract;
import com.rentflow.module.contract.domain.ContractStatus;
import com.rentflow.module.contract.dto.DocumentUrlResponse;
import com.rentflow.module.contract.repository.ContractMemberRepository;
import com.rentflow.module.contract.repository.ContractRepository;
import com.rentflow.security.UserPrincipal;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class InvoiceCalculationService {

    private final InvoiceRepository invoiceRepository;
    private final InvoiceItemRepository invoiceItemRepository;
    private final MeterReadingRepository meterReadingRepository;
    private final ContractRepository contractRepository;
    private final ContractMemberRepository contractMemberRepository;
    private final ServiceConfigRepository serviceConfigRepository;
    private final BuildingRepository buildingRepository;
    private final RoomRepository roomRepository;
    private final UserRepository userRepository;
    private final BuildingAccessService buildingAccessService;
    private final ServiceFeeCalculatorFactory calculatorFactory;
    private final VietQrGenerator vietQrGenerator;
    private final PresignedUploadPort presignedUploadPort;
    private final MinioProperties minioProperties;

    @Transactional
    public List<InvoiceResponse> generateBatchInvoices(
            GenerateBatchInvoicesRequest request,
            UserPrincipal principal
    ) {
        Building building = buildingAccessService.requireBuildingAccess(request.buildingId(), principal);
        YearMonth ym = YearMonth.parse(request.billingMonth());
        LocalDate monthStart = ym.atDay(1);
        LocalDate monthEnd = ym.atEndOfMonth();
        int daysInMonth = ym.lengthOfMonth();

        List<Contract> activeContracts = contractRepository.findByBuildingIdOrderByCreatedAtDesc(building.getId())
                .stream()
                .filter(c -> c.getStatus() == ContractStatus.ACTIVE)
                .filter(c -> !c.getStartDate().isAfter(monthEnd) && !c.getEndDate().isBefore(monthStart))
                .toList();

        if (activeContracts.isEmpty()) {
            return List.of();
        }

        List<ServiceConfig> activeServices = serviceConfigRepository
                .findByBuildingIdOrderByServiceTypeAscCreatedAtAsc(building.getId())
                .stream()
                .filter(s -> Boolean.TRUE.equals(s.getIsActive()))
                .toList();

        // Batch pre-fetch to avoid N+1 queries inside the contract loop
        Set<UUID> existingContractIds = invoiceRepository
                .findByBuildingIdAndBillingMonth(building.getId(), request.billingMonth())
                .stream()
                .map(Invoice::getContractId)
                .collect(Collectors.toSet());

        List<Contract> contractsToBill = activeContracts.stream()
                .filter(c -> !existingContractIds.contains(c.getId()))
                .toList();
        if (contractsToBill.isEmpty()) {
            return List.of();
        }

        Set<UUID> contractIds = contractsToBill.stream().map(Contract::getId).collect(Collectors.toSet());
        Map<UUID, Long> memberCountByContract = contractMemberRepository
                .countActiveMembersByContractIds(contractIds)
                .stream()
                .collect(Collectors.toMap(
                        ContractMemberRepository.ContractActiveMemberCount::getContractId,
                        ContractMemberRepository.ContractActiveMemberCount::getActiveCount
                ));

        Map<UUID, Map<UUID, MeterReading>> readingsByRoomAndService = meterReadingRepository
                .findByBuildingIdAndBillingMonthOrderByRecordedAtDesc(building.getId(), request.billingMonth())
                .stream()
                .collect(Collectors.groupingBy(
                        MeterReading::getRoomId,
                        Collectors.toMap(MeterReading::getServiceConfigId, Function.identity(), (a, b) -> a)
                ));

        Set<UUID> roomIds = contractsToBill.stream().map(Contract::getRoomId).collect(Collectors.toSet());
        Map<UUID, Room> roomsById = roomRepository.findAllById(roomIds)
                .stream()
                .collect(Collectors.toMap(Room::getId, Function.identity()));

        List<Invoice> createdInvoices = new ArrayList<>();
        LocalDate issueDate = LocalDate.now();
        LocalDate dueDate = issueDate.plusDays(building.getPaymentDueDays());

        for (Contract contract : contractsToBill) {
            int activeOccupants = (int) Math.max(
                    1L,
                    memberCountByContract.getOrDefault(contract.getId(), 1L)
            );

            LocalDate effectiveStart = contract.getStartDate().isAfter(monthStart) ? contract.getStartDate() : monthStart;
            LocalDate effectiveEnd = contract.getEndDate().isBefore(monthEnd) ? contract.getEndDate() : monthEnd;
            int billedDays = (int) ChronoUnit.DAYS.between(effectiveStart, effectiveEnd) + 1;

            Map<UUID, MeterReading> readingByService = readingsByRoomAndService.getOrDefault(
                    contract.getRoomId(), Map.of()
            );

            Invoice invoice = Invoice.builder()
                    .invoiceCode(generateInvoiceCode(request.billingMonth()))
                    .buildingId(building.getId())
                    .roomId(contract.getRoomId())
                    .contractId(contract.getId())
                    .tenantUserId(contract.getTenantUserId())
                    .billingMonth(request.billingMonth())
                    .issueDate(issueDate)
                    .dueDate(dueDate)
                    .status(InvoiceStatus.DRAFT)
                    .build();

            Invoice savedInvoice = invoiceRepository.save(invoice);
            List<InvoiceItem> items = new ArrayList<>();
            BigDecimal subtotal = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

            // 1. Room Rent (full month or prorated via ProratedRentFeeCalculator)
            if (billedDays < daysInMonth) {
                FeeCalculationResult prorated = calculatorFactory.getCalculator(PricingModel.PRORATED_RENT)
                        .calculate(new FeeCalculationContext(
                                null, BigDecimal.ZERO, activeOccupants, contract.getMonthlyRent(), billedDays, daysInMonth
                        ));
                items.add(InvoiceItem.builder()
                        .invoiceId(savedInvoice.getId())
                        .itemType(InvoiceItemType.PRORATED_RENT)
                        .description("Tiền phòng lẻ ngày tháng " + request.billingMonth() + " (" + billedDays + "/" + daysInMonth + " ngày)")
                        .quantity(prorated.quantity())
                        .unitLabel(prorated.unitLabel())
                        .unitPriceSnapshot(prorated.unitPriceSnapshot())
                        .amount(prorated.amount())
                        .metadata(prorated.metadata())
                        .build());
                subtotal = subtotal.add(prorated.amount());
            } else {
                BigDecimal rent = contract.getMonthlyRent().setScale(2, RoundingMode.HALF_UP);
                items.add(InvoiceItem.builder()
                        .invoiceId(savedInvoice.getId())
                        .itemType(InvoiceItemType.RENT)
                        .description("Tiền thuê phòng tháng " + request.billingMonth())
                        .quantity(BigDecimal.ONE.setScale(2, RoundingMode.HALF_UP))
                        .unitLabel("tháng")
                        .unitPriceSnapshot(rent)
                        .amount(rent)
                        .build());
                subtotal = subtotal.add(rent);
            }

            // 2. Active Building Services via Strategy Pattern
            for (ServiceConfig svc : activeServices) {
                if (svc.getPricingModel() == PricingModel.PRORATED_RENT) {
                    continue;
                }
                MeterReading reading = readingByService.get(svc.getId());
                if ((svc.getPricingModel() == PricingModel.METER || svc.getPricingModel() == PricingModel.TIERED)
                        && reading == null) {
                    continue;
                }

                BigDecimal usage = reading != null ? reading.getUsageAmount() : BigDecimal.ZERO;
                FeeCalculationResult result = calculatorFactory.getCalculator(svc.getPricingModel())
                        .calculate(new FeeCalculationContext(
                                svc, usage, activeOccupants, contract.getMonthlyRent(), billedDays, daysInMonth
                        ));

                String desc = svc.getName();
                if (reading != null) {
                    desc = String.format(
                            "%s (%s → %s)",
                            svc.getName(),
                            reading.getPreviousIndex().stripTrailingZeros().toPlainString(),
                            reading.getCurrentIndex().stripTrailingZeros().toPlainString()
                    );
                }

                items.add(InvoiceItem.builder()
                        .invoiceId(savedInvoice.getId())
                        .itemType(mapServiceItemType(svc.getServiceType()))
                        .description(desc)
                        .quantity(result.quantity())
                        .unitLabel(result.unitLabel())
                        .unitPriceSnapshot(result.unitPriceSnapshot())
                        .amount(result.amount())
                        .meterReadingId(reading != null ? reading.getId() : null)
                        .metadata(result.metadata())
                        .build());
                subtotal = subtotal.add(result.amount());
            }

            invoiceItemRepository.saveAll(items);

            savedInvoice.setSubtotalAmount(subtotal.setScale(2, RoundingMode.HALF_UP));
            savedInvoice.setAdjustmentAmount(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
            savedInvoice.setTotalAmount(subtotal.setScale(2, RoundingMode.HALF_UP));
            Room room = roomsById.get(contract.getRoomId());
            String transferNote = buildTransferContent(savedInvoice, building, room);
            savedInvoice.setVietqrContent(vietQrGenerator.buildVietQrUrl(building, savedInvoice.getTotalAmount(), transferNote));

            createdInvoices.add(invoiceRepository.save(savedInvoice));
        }

        return enrichInvoicesBatch(createdInvoices, true);
    }

    @Transactional
    public InvoiceResponse addAdjustment(
            UUID invoiceId,
            AddInvoiceAdjustmentRequest request,
            UserPrincipal principal
    ) {
        Invoice invoice = requireInvoiceForManage(invoiceId, principal);
        if (invoice.getStatus() != InvoiceStatus.DRAFT) {
            throw new BusinessException(
                    ErrorCode.INVALID_REQUEST,
                    "Chỉ có thể thêm khoản phát sinh điều chỉnh trên hóa đơn Nháp (DRAFT)"
            );
        }

        BigDecimal adjAmount = request.amount().setScale(2, RoundingMode.HALF_UP);
        InvoiceItem item = InvoiceItem.builder()
                .invoiceId(invoice.getId())
                .itemType(InvoiceItemType.ADJUSTMENT)
                .description(request.description().trim())
                .quantity(BigDecimal.ONE.setScale(2, RoundingMode.HALF_UP))
                .unitLabel("lần")
                .unitPriceSnapshot(adjAmount)
                .amount(adjAmount)
                .build();
        invoiceItemRepository.save(item);

        BigDecimal newAdjustment = invoice.getAdjustmentAmount().add(adjAmount).setScale(2, RoundingMode.HALF_UP);
        BigDecimal newTotal = invoice.getSubtotalAmount().add(newAdjustment)
                .max(BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP);

        invoice.setAdjustmentAmount(newAdjustment);
        invoice.setTotalAmount(newTotal);

        Building building = buildingRepository.findById(invoice.getBuildingId()).orElse(null);
        Room room = roomRepository.findById(invoice.getRoomId()).orElse(null);
        String transferNote = buildTransferContent(invoice, building, room);
        invoice.setVietqrContent(vietQrGenerator.buildVietQrUrl(building, newTotal, transferNote));

        return enrichSingleInvoice(invoiceRepository.save(invoice));
    }

    @Transactional(readOnly = true)
    public List<InvoiceResponse> listManageInvoices(
            UUID buildingId,
            String billingMonth,
            InvoiceStatus status,
            UserPrincipal principal
    ) {
        List<Building> buildings = buildingId != null
                ? List.of(buildingAccessService.requireBuildingAccess(buildingId, principal))
                : buildingAccessService.listAccessibleBuildings(principal);
        if (buildings.isEmpty()) {
            return List.of();
        }
        Map<UUID, Building> buildingsById = buildings.stream()
                .collect(Collectors.toMap(Building::getId, Function.identity()));

        List<Invoice> invoices = buildingId != null
                ? invoiceRepository.findByBuildingIdOrderByBillingMonthDescCreatedAtDesc(buildingId)
                : invoiceRepository.findByBuildingIdInOrderByBillingMonthDescCreatedAtDesc(buildingsById.keySet());

        List<Invoice> filtered = invoices.stream()
                .filter(i -> billingMonth == null || billingMonth.isBlank() || i.getBillingMonth().equals(billingMonth))
                .filter(i -> status == null || i.getStatus() == status)
                .toList();

        return enrichInvoiceList(filtered, buildingsById);
    }

    @Transactional(readOnly = true)
    public InvoiceResponse getManageInvoice(UUID invoiceId, UserPrincipal principal) {
        return enrichSingleInvoice(requireInvoiceForManage(invoiceId, principal));
    }

    @Transactional(readOnly = true)
    public DocumentUrlResponse getInvoicePdfUrl(UUID invoiceId, UserPrincipal principal) {
        Invoice invoice = requireInvoiceForManage(invoiceId, principal);
        if (invoice.getPdfKey() == null || invoice.getPdfKey().isBlank()) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Phiếu thu PDF chưa được khởi tạo (hãy phát hành hóa đơn trước)");
        }
        String url = presignedUploadPort.generateGetUrl(
                minioProperties.getBuckets().getDocumentsPdf(),
                invoice.getPdfKey(),
                Duration.ofMinutes(15)
        );
        return new DocumentUrlResponse(url, invoice.getInvoiceCode() + ".pdf");
    }

    public Invoice requireInvoiceForManage(UUID invoiceId, UserPrincipal principal) {
        Invoice invoice = invoiceRepository.findById(invoiceId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy hóa đơn"));
        buildingAccessService.requireBuildingAccess(invoice.getBuildingId(), principal);
        return invoice;
    }

    public InvoiceResponse enrichSingleInvoice(Invoice invoice) {
        Building building = buildingRepository.findById(invoice.getBuildingId()).orElse(null);
        Room room = roomRepository.findById(invoice.getRoomId()).orElse(null);
        User tenant = userRepository.findById(invoice.getTenantUserId()).orElse(null);
        List<InvoiceItemResponse> items = invoiceItemRepository.findByInvoiceIdOrderByCreatedAtAsc(invoice.getId())
                .stream()
                .map(this::toItemResponse)
                .toList();
        return toResponse(invoice, building, room, tenant, items);
    }

    public List<InvoiceResponse> enrichInvoicesBatch(List<Invoice> invoices, boolean includeItems) {
        if (invoices.isEmpty()) {
            return List.of();
        }
        Set<UUID> buildingIds = invoices.stream().map(Invoice::getBuildingId).collect(Collectors.toSet());
        Map<UUID, Building> buildingsById = buildingRepository.findAllById(buildingIds)
                .stream()
                .collect(Collectors.toMap(Building::getId, Function.identity()));

        Set<UUID> roomIds = invoices.stream().map(Invoice::getRoomId).collect(Collectors.toSet());
        Map<UUID, Room> roomsById = roomRepository.findAllById(roomIds)
                .stream()
                .collect(Collectors.toMap(Room::getId, Function.identity()));

        Set<UUID> tenantIds = invoices.stream().map(Invoice::getTenantUserId).collect(Collectors.toSet());
        Map<UUID, User> usersById = userRepository.findAllById(tenantIds)
                .stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));

        Map<UUID, List<InvoiceItemResponse>> itemsByInvoice = Map.of();
        if (includeItems) {
            Set<UUID> invoiceIds = invoices.stream().map(Invoice::getId).collect(Collectors.toSet());
            itemsByInvoice = invoiceItemRepository.findByInvoiceIdInOrderByCreatedAtAsc(invoiceIds)
                    .stream()
                    .collect(Collectors.groupingBy(
                            InvoiceItem::getInvoiceId,
                            Collectors.mapping(this::toItemResponse, Collectors.toList())
                    ));
        }

        Map<UUID, List<InvoiceItemResponse>> finalItemsMap = itemsByInvoice;
        return invoices.stream()
                .map(inv -> toResponse(
                        inv,
                        buildingsById.get(inv.getBuildingId()),
                        roomsById.get(inv.getRoomId()),
                        usersById.get(inv.getTenantUserId()),
                        finalItemsMap.getOrDefault(inv.getId(), List.of())
                ))
                .toList();
    }

    private List<InvoiceResponse> enrichInvoiceList(List<Invoice> invoices, Map<UUID, Building> buildingsById) {
        if (invoices.isEmpty()) {
            return List.of();
        }
        Set<UUID> roomIds = invoices.stream().map(Invoice::getRoomId).collect(Collectors.toSet());
        Map<UUID, Room> roomsById = roomRepository.findAllById(roomIds)
                .stream()
                .collect(Collectors.toMap(Room::getId, Function.identity()));

        Set<UUID> tenantIds = invoices.stream().map(Invoice::getTenantUserId).collect(Collectors.toSet());
        Map<UUID, User> usersById = userRepository.findAllById(tenantIds)
                .stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));

        return invoices.stream()
                .map(inv -> toResponse(
                        inv,
                        buildingsById.get(inv.getBuildingId()),
                        roomsById.get(inv.getRoomId()),
                        usersById.get(inv.getTenantUserId()),
                        List.of()
                ))
                .toList();
    }

    public String buildTransferContent(Invoice invoice, Building building, Room room) {
        String bCode = building != null ? building.getCode() : "RF";
        String rNum = room != null ? room.getRoomNumber() : "P";
        return String.format("%s %s %s %s", bCode, rNum, invoice.getBillingMonth(), invoice.getInvoiceCode())
                .replaceAll("[^A-Za-z0-9\\- ]", "");
    }

    private InvoiceItemType mapServiceItemType(ServiceType type) {
        return switch (type) {
            case ELECTRICITY -> InvoiceItemType.ELECTRICITY;
            case WATER -> InvoiceItemType.WATER;
            default -> InvoiceItemType.SERVICE;
        };
    }

    private String generateInvoiceCode(String billingMonth) {
        String compact = billingMonth.replace("-", "");
        String prefix = "INV-" + compact + "-";
        for (int i = 0; i < 10; i++) {
            String candidate = prefix + ThreadLocalRandom.current().nextInt(1000, 9999);
            if (!invoiceRepository.existsByInvoiceCode(candidate)) {
                return candidate;
            }
        }
        return prefix + UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ROOT);
    }

    private InvoiceItemResponse toItemResponse(InvoiceItem item) {
        return new InvoiceItemResponse(
                item.getId(),
                item.getItemType(),
                item.getDescription(),
                item.getQuantity(),
                item.getUnitLabel(),
                item.getUnitPriceSnapshot(),
                item.getAmount(),
                item.getMeterReadingId(),
                item.getMetadata()
        );
    }

    private InvoiceResponse toResponse(
            Invoice inv,
            Building b,
            Room r,
            User tenant,
            List<InvoiceItemResponse> items
    ) {
        BigDecimal remaining = inv.getTotalAmount().subtract(inv.getPaidAmount())
                .max(BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP);
        return new InvoiceResponse(
                inv.getId(),
                inv.getInvoiceCode(),
                inv.getBuildingId(),
                b != null ? b.getName() : "—",
                b != null ? b.getCode() : "—",
                b != null ? b.getBankCode() : null,
                b != null ? b.getBankAccountNumber() : null,
                b != null ? b.getBankAccountName() : null,
                inv.getRoomId(),
                r != null ? r.getRoomNumber() : "—",
                inv.getContractId(),
                inv.getTenantUserId(),
                tenant != null ? tenant.getFullName() : "—",
                tenant != null ? tenant.getPhone() : "—",
                tenant != null ? tenant.getEmail() : "—",
                inv.getBillingMonth(),
                inv.getIssueDate(),
                inv.getDueDate(),
                inv.getSubtotalAmount(),
                inv.getAdjustmentAmount(),
                inv.getTotalAmount(),
                inv.getPaidAmount(),
                remaining,
                inv.getStatus(),
                inv.getPdfKey() != null,
                inv.getVietqrContent(),
                inv.getNotes(),
                inv.getIssuedAt(),
                inv.getPaidAt(),
                items,
                inv.getCreatedAt()
        );
    }
}
