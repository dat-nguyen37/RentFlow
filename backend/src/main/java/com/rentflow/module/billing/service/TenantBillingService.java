package com.rentflow.module.billing.service;

import com.rentflow.common.exception.BusinessException;
import com.rentflow.common.exception.ErrorCode;
import com.rentflow.common.port.PresignedUploadPort;
import com.rentflow.config.MinioProperties;
import com.rentflow.module.billing.domain.Invoice;
import com.rentflow.module.billing.domain.InvoiceStatus;
import com.rentflow.module.billing.domain.MeterReading;
import com.rentflow.module.billing.dto.InvoiceResponse;
import com.rentflow.module.billing.dto.MeterReadingResponse;
import com.rentflow.module.billing.repository.InvoiceRepository;
import com.rentflow.module.billing.repository.MeterReadingRepository;
import com.rentflow.module.building.domain.Room;
import com.rentflow.module.building.domain.ServiceConfig;
import com.rentflow.module.building.repository.RoomRepository;
import com.rentflow.module.building.repository.ServiceConfigRepository;
import com.rentflow.module.contract.domain.Contract;
import com.rentflow.module.contract.dto.DocumentUrlResponse;
import com.rentflow.module.contract.repository.ContractRepository;
import com.rentflow.security.UserPrincipal;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TenantBillingService {

    private static final Duration PRESIGN_TTL = Duration.ofMinutes(15);

    private final InvoiceRepository invoiceRepository;
    private final MeterReadingRepository meterReadingRepository;
    private final ContractRepository contractRepository;
    private final RoomRepository roomRepository;
    private final ServiceConfigRepository serviceConfigRepository;
    private final InvoiceCalculationService invoiceCalculationService;
    private final PresignedUploadPort presignedUploadPort;
    private final MinioProperties minioProperties;

    @Transactional(readOnly = true)
    public List<InvoiceResponse> listTenantInvoices(UserPrincipal principal) {
        return invoiceRepository.findByTenantUserIdOrderByBillingMonthDescCreatedAtDesc(principal.getId())
                .stream()
                .filter(inv -> inv.getStatus() != InvoiceStatus.DRAFT)
                .map(invoiceCalculationService::enrichSingleInvoice)
                .toList();
    }

    @Transactional(readOnly = true)
    public InvoiceResponse getTenantInvoice(UUID invoiceId, UserPrincipal principal) {
        Invoice invoice = invoiceRepository.findById(invoiceId)
                .filter(inv -> inv.getTenantUserId().equals(principal.getId()))
                .filter(inv -> inv.getStatus() != InvoiceStatus.DRAFT)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy hóa đơn"));
        return invoiceCalculationService.enrichSingleInvoice(invoice);
    }

    @Transactional(readOnly = true)
    public DocumentUrlResponse getTenantInvoicePdfUrl(UUID invoiceId, UserPrincipal principal) {
        Invoice invoice = invoiceRepository.findById(invoiceId)
                .filter(inv -> inv.getTenantUserId().equals(principal.getId()))
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy hóa đơn"));
        if (invoice.getPdfKey() == null || invoice.getPdfKey().isBlank()) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Phiếu thu PDF đang được khởi tạo");
        }
        String url = presignedUploadPort.generateGetUrl(
                minioProperties.getBuckets().getDocumentsPdf(),
                invoice.getPdfKey(),
                PRESIGN_TTL
        );
        return new DocumentUrlResponse(url, invoice.getInvoiceCode() + ".pdf");
    }

    @Transactional(readOnly = true)
    public List<MeterReadingResponse> listTenantMeterReadings(String billingMonth, UserPrincipal principal) {
        List<Contract> contracts = contractRepository.findByTenantUserIdOrderByCreatedAtDesc(principal.getId());
        if (contracts.isEmpty()) {
            return List.of();
        }
        Set<UUID> roomIds = contracts.stream().map(Contract::getRoomId).collect(Collectors.toSet());
        List<MeterReading> readings = roomIds.stream()
                .flatMap(roomId -> (billingMonth != null && !billingMonth.isBlank())
                        ? meterReadingRepository.findByRoomIdAndBillingMonth(roomId, billingMonth).stream()
                        : meterReadingRepository.findByBuildingIdOrderByBillingMonthDescRecordedAtDesc(
                                contracts.stream().filter(c -> c.getRoomId().equals(roomId)).findFirst().orElseThrow().getBuildingId()
                        ).stream().filter(r -> r.getRoomId().equals(roomId)))
                .toList();

        if (readings.isEmpty()) {
            return List.of();
        }

        Map<UUID, Room> roomsById = roomRepository.findAllById(roomIds)
                .stream().collect(Collectors.toMap(Room::getId, Function.identity()));
        Set<UUID> svcIds = readings.stream().map(MeterReading::getServiceConfigId).collect(Collectors.toSet());
        Map<UUID, ServiceConfig> servicesById = serviceConfigRepository.findAllById(svcIds)
                .stream().collect(Collectors.toMap(ServiceConfig::getId, Function.identity()));

        return readings.stream()
                .map(r -> {
                    Room room = roomsById.get(r.getRoomId());
                    ServiceConfig svc = servicesById.get(r.getServiceConfigId());
                    String photoUrl = presignedUploadPort.generateGetUrl(
                            minioProperties.getBuckets().getMeterPhotos(),
                            r.getPhotoKey(),
                            PRESIGN_TTL
                    );
                    return new MeterReadingResponse(
                            r.getId(),
                            r.getBuildingId(),
                            r.getRoomId(),
                            room != null ? room.getRoomNumber() : "—",
                            r.getServiceConfigId(),
                            svc != null ? svc.getName() : "—",
                            svc != null ? svc.getServiceType() : null,
                            svc != null ? svc.getUnitLabel() : "",
                            r.getBillingMonth(),
                            r.getPreviousIndex(),
                            r.getCurrentIndex(),
                            r.getUsageAmount(),
                            r.getPhotoKey(),
                            photoUrl,
                            r.getRecordedBy(),
                            "Chủ trọ",
                            r.getRecordedAt(),
                            r.getNotes()
                    );
                })
                .toList();
    }
}
