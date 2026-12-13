package com.rentflow.infrastructure.seed;

import com.rentflow.module.auth.domain.User;
import com.rentflow.module.auth.domain.UserRole;
import com.rentflow.module.auth.domain.UserStatus;
import com.rentflow.module.auth.repository.UserRepository;
import com.rentflow.module.billing.domain.Invoice;
import com.rentflow.module.billing.domain.InvoiceItem;
import com.rentflow.module.billing.domain.InvoiceItemType;
import com.rentflow.module.billing.domain.InvoiceStatus;
import com.rentflow.module.billing.domain.MeterReading;
import com.rentflow.module.billing.repository.InvoiceItemRepository;
import com.rentflow.module.billing.repository.InvoiceRepository;
import com.rentflow.module.billing.repository.MeterReadingRepository;
import com.rentflow.module.billing.service.VietQrGenerator;
import com.rentflow.module.building.domain.AssetCondition;
import com.rentflow.module.building.domain.Building;
import com.rentflow.module.building.domain.BuildingStaff;
import com.rentflow.module.building.domain.PricingModel;
import com.rentflow.module.building.domain.Room;
import com.rentflow.module.building.domain.RoomAsset;
import com.rentflow.module.building.domain.RoomStatus;
import com.rentflow.module.building.domain.ServiceConfig;
import com.rentflow.module.building.domain.ServiceType;
import com.rentflow.module.building.domain.TierRule;
import com.rentflow.module.building.repository.BuildingRepository;
import com.rentflow.module.building.repository.BuildingStaffRepository;
import com.rentflow.module.building.repository.RoomAssetRepository;
import com.rentflow.module.building.repository.RoomRepository;
import com.rentflow.module.building.repository.ServiceConfigRepository;
import com.rentflow.module.contract.domain.Contract;
import com.rentflow.module.contract.domain.ContractMember;
import com.rentflow.module.contract.domain.ContractStatus;
import com.rentflow.module.contract.repository.ContractMemberRepository;
import com.rentflow.module.contract.repository.ContractRepository;
import com.rentflow.module.expense.domain.BuildingExpense;
import com.rentflow.module.expense.domain.ExpenseCategory;
import com.rentflow.module.expense.repository.BuildingExpenseRepository;
import com.rentflow.module.maintenance.domain.MaintenanceCategory;
import com.rentflow.module.maintenance.domain.MaintenancePriority;
import com.rentflow.module.maintenance.domain.MaintenanceStatus;
import com.rentflow.module.maintenance.domain.MaintenanceTicket;
import com.rentflow.module.maintenance.repository.MaintenanceTicketRepository;
import com.rentflow.module.marketplace.domain.BookingStatus;
import com.rentflow.module.marketplace.domain.BookingType;
import com.rentflow.module.marketplace.domain.RoomBooking;
import com.rentflow.module.marketplace.repository.RoomBookingRepository;
import com.rentflow.module.notification.domain.InAppNotification;
import com.rentflow.module.notification.domain.NotificationType;
import com.rentflow.module.notification.repository.InAppNotificationRepository;
import com.rentflow.module.payment.domain.PaymentMethod;
import com.rentflow.module.payment.domain.PaymentTransaction;
import com.rentflow.module.payment.repository.PaymentTransactionRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Idempotent demo data seeder (~200+ realistic Vietnamese records across all 16 tables).
 * Runs once when demo owner account (owner@rentflow.vn) does not yet exist.
 * Demo password for all seeded accounts: 12345678
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class DevDataSeeder implements ApplicationRunner {

    private static final String DEMO_OWNER_EMAIL = "owner@rentflow.vn";
    private static final String DEMO_PASSWORD_RAW = "12345678";

    private static final List<List<String>> ROOM_PHOTO_SETS = List.of(
            List.of(
                    "https://images.unsplash.com/photo-1522708323590-d24dbb6b0267?auto=format&fit=crop&w=1000&q=80",
                    "https://images.unsplash.com/photo-1502672260266-1c1ef2d93688?auto=format&fit=crop&w=1000&q=80",
                    "https://images.unsplash.com/photo-1560448204-e02f11c3d0e2?auto=format&fit=crop&w=1000&q=80"
            ),
            List.of(
                    "https://images.unsplash.com/photo-1560185007-cde436f6a4d0?auto=format&fit=crop&w=1000&q=80",
                    "https://images.unsplash.com/photo-1560185127-6ed189bf02f4?auto=format&fit=crop&w=1000&q=80"
            ),
            List.of(
                    "https://images.unsplash.com/photo-1505693416388-ac5ce068fe85?auto=format&fit=crop&w=1000&q=80",
                    "https://images.unsplash.com/photo-1554995207-c18c203602cb?auto=format&fit=crop&w=1000&q=80"
            ),
            List.of(
                    "https://images.unsplash.com/photo-1595526114035-0d45ed16cfbf?auto=format&fit=crop&w=1000&q=80",
                    "https://images.unsplash.com/photo-1616594039964-ae9021a400a0?auto=format&fit=crop&w=1000&q=80"
            )
    );

    private final UserRepository userRepository;
    private final BuildingRepository buildingRepository;
    private final BuildingStaffRepository buildingStaffRepository;
    private final RoomRepository roomRepository;
    private final RoomAssetRepository roomAssetRepository;
    private final ServiceConfigRepository serviceConfigRepository;
    private final RoomBookingRepository roomBookingRepository;
    private final ContractRepository contractRepository;
    private final ContractMemberRepository contractMemberRepository;
    private final MeterReadingRepository meterReadingRepository;
    private final InvoiceRepository invoiceRepository;
    private final InvoiceItemRepository invoiceItemRepository;
    private final PaymentTransactionRepository paymentTransactionRepository;
    private final BuildingExpenseRepository buildingExpenseRepository;
    private final MaintenanceTicketRepository maintenanceTicketRepository;
    private final InAppNotificationRepository notificationRepository;
    private final PasswordEncoder passwordEncoder;
    private final VietQrGenerator vietQrGenerator;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (userRepository.existsByEmailIgnoreCase(DEMO_OWNER_EMAIL)) {
            log.debug("DevDataSeeder skipped: demo owner {} already exists.", DEMO_OWNER_EMAIL);
            return;
        }

        log.info("DevDataSeeder: Seeding ~200+ realistic Vietnamese demo records...");
        String encodedPass = passwordEncoder.encode(DEMO_PASSWORD_RAW);

        // 1. USERS (1 Owner, 2 Managers, 12 Tenants = 15)
        User owner = userRepository.save(User.builder()
                .fullName("Nguyễn Minh Quân")
                .email(DEMO_OWNER_EMAIL)
                .phone("0901000001")
                .passwordHash(encodedPass)
                .role(UserRole.OWNER)
                .status(UserStatus.ACTIVE)
                .identityNumber("079091001234")
                .address("Quận Bình Thạnh, TP. Hồ Chí Minh")
                .build());

        User manager1 = userRepository.save(User.builder()
                .fullName("Trần Thị Hồng Nhung")
                .email("manager1@rentflow.vn")
                .phone("0902000001")
                .passwordHash(encodedPass)
                .role(UserRole.MANAGER)
                .status(UserStatus.ACTIVE)
                .build());

        User manager2 = userRepository.save(User.builder()
                .fullName("Lê Hoàng Phúc")
                .email("manager2@rentflow.vn")
                .phone("0902000002")
                .passwordHash(encodedPass)
                .role(UserRole.MANAGER)
                .status(UserStatus.ACTIVE)
                .build());

        String[] tenantNames = {
                "Phạm Anh Tuấn", "Lê Thị Minh Thư", "Võ Quốc Bảo", "Đỗ Ngọc Hân",
                "Hoàng Gia Huy", "Bùi Thanh Thảo", "Đặng Hữu Phước", "Ngô Khánh Linh",
                "Dương Nhật Nam", "Trương Mỹ Duyên", "Phan Trọng Nghĩa", "Vũ Quỳnh Như"
        };
        List<User> tenants = new ArrayList<>();
        for (int i = 0; i < tenantNames.length; i++) {
            tenants.add(userRepository.save(User.builder()
                    .fullName(tenantNames[i])
                    .email("tenant" + (i + 1) + "@rentflow.vn")
                    .phone(String.format("09130000%02d", i + 1))
                    .passwordHash(encodedPass)
                    .role(UserRole.TENANT)
                    .status(UserStatus.ACTIVE)
                    .identityNumber(String.format("0792000012%02d", i + 1))
                    .build()));
        }

        // 2. BUILDINGS (4)
        Building b1 = buildingRepository.save(Building.builder()
                .ownerId(owner.getId())
                .name("RentFlow Residence Bình Thạnh")
                .code("BT-01")
                .address("128 Điện Biên Phủ")
                .ward("Phường 17")
                .district("Quận Bình Thạnh")
                .city("TP. Hồ Chí Minh")
                .totalFloors(4)
                .description("Căn hộ dịch vụ cao cấp gần ĐH Hutech, Ngã tư Hàng Xanh, thang máy, vân tay 24/7.")
                .bankCode("MB")
                .bankAccountNumber("0901000001")
                .bankAccountName("NGUYEN MINH QUAN")
                .billingDay(1)
                .paymentDueDays(5)
                .isActive(true)
                .build());

        Building b2 = buildingRepository.save(Building.builder()
                .ownerId(owner.getId())
                .name("GreenHouse Studio Quận 7")
                .code("Q7-02")
                .address("45 Nguyễn Thị Thập")
                .ward("Phường Tân Phú")
                .district("Quận 7")
                .city("TP. Hồ Chí Minh")
                .totalFloors(4)
                .description("Khu studio hiện đại gần ĐH Tôn Đức Thắng, Lotte Mart, ban công thoáng mát.")
                .bankCode("VCB")
                .bankAccountNumber("1029384756")
                .bankAccountName("NGUYEN MINH QUAN")
                .billingDay(5)
                .paymentDueDays(5)
                .isActive(true)
                .build());

        Building b3 = buildingRepository.save(Building.builder()
                .ownerId(owner.getId())
                .name("Sunrise Home Thủ Đức")
                .code("TD-03")
                .address("88 Võ Văn Ngân")
                .ward("Phường Bình Thọ")
                .district("TP. Thủ Đức")
                .city("TP. Hồ Chí Minh")
                .totalFloors(3)
                .description("Nhà trọ mới xây gần Làng Đại học, bãi xe tầng hầm rộng, giờ giấc tự do.")
                .bankCode("TCB")
                .bankAccountNumber("19034567890123")
                .bankAccountName("NGUYEN MINH QUAN")
                .billingDay(1)
                .paymentDueDays(7)
                .isActive(true)
                .build());

        Building b4 = buildingRepository.save(Building.builder()
                .ownerId(owner.getId())
                .name("Harmony House Cầu Giấy")
                .code("CG-04")
                .address("62 Xuân Thủy")
                .ward("Phường Dịch Vọng Hậu")
                .district("Quận Cầu Giấy")
                .city("Hà Nội")
                .totalFloors(5)
                .description("Chung cư mini full đồ gần ĐH Quốc Gia Hà Nội, PCCC đạt chuẩn, máy giặt riêng.")
                .bankCode("VIB")
                .bankAccountNumber("0123456789")
                .bankAccountName("NGUYEN MINH QUAN")
                .billingDay(1)
                .paymentDueDays(5)
                .isActive(true)
                .build());

        List<Building> buildings = List.of(b1, b2, b3, b4);

        // 3. BUILDING STAFF (3)
        buildingStaffRepository.save(BuildingStaff.builder().buildingId(b1.getId()).userId(manager1.getId()).assignedBy(owner.getId()).build());
        buildingStaffRepository.save(BuildingStaff.builder().buildingId(b2.getId()).userId(manager1.getId()).assignedBy(owner.getId()).build());
        buildingStaffRepository.save(BuildingStaff.builder().buildingId(b3.getId()).userId(manager2.getId()).assignedBy(owner.getId()).build());

        // 4. SERVICE CONFIGS (4 per building = 16)
        List<ServiceConfig> elecConfigs = new ArrayList<>();
        List<ServiceConfig> waterConfigs = new ArrayList<>();
        for (int bi = 0; bi < buildings.size(); bi++) {
            Building b = buildings.get(bi);
            ServiceConfig elec = serviceConfigRepository.save(bi == 0
                    ? ServiceConfig.builder()
                            .buildingId(b.getId())
                            .serviceType(ServiceType.ELECTRICITY)
                            .name("Điện sinh hoạt bậc thang EVN")
                            .pricingModel(PricingModel.TIERED)
                            .unitPrice(BigDecimal.ZERO)
                            .unitLabel("kWh")
                            .tierRules(List.of(
                                    new TierRule(new BigDecimal("0"), new BigDecimal("50"), new BigDecimal("1806")),
                                    new TierRule(new BigDecimal("50"), new BigDecimal("100"), new BigDecimal("1866")),
                                    new TierRule(new BigDecimal("100"), null, new BigDecimal("2500"))
                            ))
                            .isMandatory(true)
                            .isActive(true)
                            .build()
                    : ServiceConfig.builder()
                            .buildingId(b.getId())
                            .serviceType(ServiceType.ELECTRICITY)
                            .name("Tiền điện đồng hồ")
                            .pricingModel(PricingModel.METER)
                            .unitPrice(new BigDecimal("3800.00"))
                            .unitLabel("kWh")
                            .isMandatory(true)
                            .isActive(true)
                            .build());
            elecConfigs.add(elec);

            ServiceConfig water = serviceConfigRepository.save(ServiceConfig.builder()
                    .buildingId(b.getId())
                    .serviceType(ServiceType.WATER)
                    .name("Tiền nước sinh hoạt")
                    .pricingModel(PricingModel.METER)
                    .unitPrice(new BigDecimal("18000.00"))
                    .unitLabel("m³")
                    .isMandatory(true)
                    .isActive(true)
                    .build());
            waterConfigs.add(water);

            serviceConfigRepository.save(ServiceConfig.builder()
                    .buildingId(b.getId())
                    .serviceType(ServiceType.INTERNET)
                    .name("Internet Wi-Fi 6 tốc độ cao")
                    .pricingModel(PricingModel.FIXED_ROOM)
                    .unitPrice(new BigDecimal("120000.00"))
                    .unitLabel("phòng/tháng")
                    .isMandatory(true)
                    .isActive(true)
                    .build());

            serviceConfigRepository.save(ServiceConfig.builder()
                    .buildingId(b.getId())
                    .serviceType(ServiceType.TRASH)
                    .name("Vệ sinh & Rác sinh hoạt")
                    .pricingModel(PricingModel.PER_PERSON)
                    .unitPrice(new BigDecimal("30000.00"))
                    .unitLabel("người/tháng")
                    .isMandatory(true)
                    .isActive(true)
                    .build());
        }

        // 5. ROOMS (6 per building = 24) + ROOM ASSETS (36)
        List<Room> allRooms = new ArrayList<>();
        List<Room> occupiedRooms = new ArrayList<>();
        List<Room> availableRooms = new ArrayList<>();
        List<Room> holdingRooms = new ArrayList<>();

        String[] listingTitles = {
                "Studio ban công nắng sáng, full nội thất cao cấp",
                "Phòng cửa sổ lớn thoáng mát, gần trường đại học",
                "Căn hộ 1PN có gác lửng, máy giặt riêng cực chill",
                "Phòng mới 100% có kệ bếp, khóa vân tay an ninh",
                "Studio view thành phố, thang máy, bãi xe tầng hầm",
                "Phòng rộng cho 2-3 người ở, điện nước giá chuẩn"
        };

        for (int bi = 0; bi < buildings.size(); bi++) {
            Building b = buildings.get(bi);
            for (int ri = 0; ri < 6; ri++) {
                int floor = (ri / 2) + 1;
                String roomNum = String.format("P.%d0%d", floor, (ri % 2) + 1);
                RoomStatus status;
                boolean isListed;
                if (ri < 3) {
                    status = RoomStatus.OCCUPIED;
                    isListed = false;
                } else if (ri == 3) {
                    status = RoomStatus.AVAILABLE;
                    isListed = true;
                } else if (ri == 4) {
                    status = bi < 2 ? RoomStatus.HOLDING : RoomStatus.AVAILABLE;
                    isListed = true;
                } else {
                    status = bi == 3 ? RoomStatus.MAINTENANCE : RoomStatus.AVAILABLE;
                    isListed = status == RoomStatus.AVAILABLE;
                }

                BigDecimal baseRent = new BigDecimal(3_200_000 + (bi * 400_000) + (ri * 250_000))
                        .setScale(2, RoundingMode.HALF_UP);
                BigDecimal area = new BigDecimal(20 + ri * 3 + bi * 2).setScale(2, RoundingMode.HALF_UP);

                List<String> amenities = ri % 2 == 0
                        ? List.of("Máy lạnh", "Nóng lạnh", "Tủ lạnh", "Ban công", "Khóa vân tay", "Wi-Fi riêng")
                        : List.of("Máy lạnh", "Nóng lạnh", "Giường nệm", "Tủ quần áo", "Kệ bếp", "Thang máy");

                Room room = roomRepository.save(Room.builder()
                        .buildingId(b.getId())
                        .roomNumber(roomNum)
                        .floor(floor)
                        .areaSqm(area)
                        .baseRent(baseRent)
                        .defaultDeposit(baseRent)
                        .maxOccupants(ri >= 4 ? 3 : 2)
                        .status(status)
                        .isListed(isListed)
                        .listingTitle(listingTitles[ri] + " — " + b.getDistrict())
                        .description("Phòng sạch đẹp, trang bị sẵn nội thất cơ bản, an ninh camera 24/7, hợp đồng điện tử minh bạch.")
                        .amenities(amenities)
                        .photos(ROOM_PHOTO_SETS.get((bi + ri) % ROOM_PHOTO_SETS.size()))
                        .build());

                allRooms.add(room);
                if (status == RoomStatus.OCCUPIED) occupiedRooms.add(room);
                else if (status == RoomStatus.AVAILABLE) availableRooms.add(room);
                else if (status == RoomStatus.HOLDING) holdingRooms.add(room);

                // Seed 2 assets per first 18 rooms (= 36 assets)
                if (allRooms.size() <= 18) {
                    roomAssetRepository.save(RoomAsset.builder()
                            .roomId(room.getId())
                            .name("Máy lạnh Inverter 1HP")
                            .category("APPLIANCE")
                            .quantity(1)
                            .condition(AssetCondition.GOOD)
                            .purchaseValue(new BigDecimal("8500000.00"))
                            .compensationValue(new BigDecimal("5000000.00"))
                            .notes("Đã vệ sinh định kỳ")
                            .build());
                    roomAssetRepository.save(RoomAsset.builder()
                            .roomId(room.getId())
                            .name("Giường gỗ + Nệm cao su 1m6")
                            .category("FURNITURE")
                            .quantity(1)
                            .condition(AssetCondition.NEW)
                            .purchaseValue(new BigDecimal("5200000.00"))
                            .compensationValue(new BigDecimal("3000000.00"))
                            .build());
                }
            }
        }

        // 6. ROOM BOOKINGS (10: Viewing & Hold Deposit)
        String[] guestNames = {
                "Nguyễn Quốc Đạt", "Trần Bảo Ngọc", "Lê Văn Sơn", "Phạm Thùy Trang",
                "Huỳnh Tấn Phát", "Đinh Thị Lan Anh", "Tạ Minh Khôi", "Lý Hải Yến",
                "Mai Thành Công", "Châu Gia Bảo"
        };
        for (int i = 0; i < guestNames.length; i++) {
            Room targetRoom = i < holdingRooms.size()
                    ? holdingRooms.get(i)
                    : availableRooms.get(i % availableRooms.size());
            boolean isHold = i < 4;
            BookingStatus bStatus = switch (i) {
                case 0 -> BookingStatus.CONFIRMED;
                case 1 -> BookingStatus.PENDING;
                case 2 -> BookingStatus.EXPIRED;
                case 3 -> BookingStatus.CANCELLED;
                case 4, 5 -> BookingStatus.PENDING;
                case 6, 7 -> BookingStatus.CONFIRMED;
                default -> BookingStatus.CANCELLED;
            };
            roomBookingRepository.save(RoomBooking.builder()
                    .buildingId(targetRoom.getBuildingId())
                    .roomId(targetRoom.getId())
                    .bookingType(isHold ? BookingType.HOLD_DEPOSIT : BookingType.VIEWING)
                    .status(bStatus)
                    .guestName(guestNames[i])
                    .guestPhone(String.format("09881230%02d", i + 1))
                    .guestEmail("guest" + (i + 1) + "@gmail.com")
                    .guestNote(isHold ? "Muốn dọn vào đầu tháng sau, ở 2 người" : "Hẹn xem phòng buổi chiều sau 17h")
                    .viewingScheduledAt(!isHold ? OffsetDateTime.now().plusDays(i % 4 + 1) : null)
                    .holdDepositAmount(isHold ? new BigDecimal("500000.00") : BigDecimal.ZERO)
                    .holdDepositPaid(isHold && bStatus == BookingStatus.CONFIRMED ? new BigDecimal("500000.00") : BigDecimal.ZERO)
                    .holdExpiresAt(isHold ? OffsetDateTime.now().plusHours(bStatus == BookingStatus.EXPIRED ? -6 : 36) : null)
                    .confirmedBy(bStatus == BookingStatus.CONFIRMED ? owner.getId() : null)
                    .confirmedAt(bStatus == BookingStatus.CONFIRMED ? OffsetDateTime.now().minusHours(4) : null)
                    .cancelledReason(bStatus == BookingStatus.CANCELLED ? "Khách thay đổi kế hoạch thuê" : null)
                    .build());
        }

        // 7. CONTRACTS (12 ACTIVE + 1 PENDING_SIGNATURES + 1 TERMINATED = 14) + MEMBERS
        LocalDate today = LocalDate.now();
        List<Contract> activeContracts = new ArrayList<>();
        for (int i = 0; i < Math.min(occupiedRooms.size(), tenants.size()); i++) {
            Room r = occupiedRooms.get(i);
            User t = tenants.get(i);
            LocalDate start = today.minusMonths(5).withDayOfMonth(1);
            // Make 2 contracts expiring within 25 days so Dashboard & Cron highlight them!
            LocalDate end = (i < 2) ? today.plusDays(15 + i * 5) : start.plusMonths(12);

            Contract c = contractRepository.save(Contract.builder()
                    .contractCode(String.format("HD-%d%02d-%04d", today.getYear(), today.getMonthValue(), 1001 + i))
                    .buildingId(r.getBuildingId())
                    .roomId(r.getId())
                    .tenantUserId(t.getId())
                    .landlordUserId(owner.getId())
                    .status(ContractStatus.ACTIVE)
                    .startDate(start)
                    .endDate(end)
                    .monthlyRent(r.getBaseRent())
                    .depositAmount(r.getDefaultDeposit())
                    .holdDepositDeducted(i % 3 == 0 ? new BigDecimal("500000.00") : BigDecimal.ZERO)
                    .depositRemainingDue(i % 3 == 0 ? r.getDefaultDeposit().subtract(new BigDecimal("500000.00")) : r.getDefaultDeposit())
                    .paymentDay(5)
                    .termsNotes("Giờ giấc tự do, giữ vệ sinh chung, báo trước 30 ngày khi kết thúc hợp đồng.")
                    .landlordSignatureKey("seed/signatures/landlord.png")
                    .landlordSignedAt(OffsetDateTime.now().minusMonths(5))
                    .landlordSignedIp("127.0.0.1")
                    .tenantSignatureKey("seed/signatures/tenant-" + (i + 1) + ".png")
                    .tenantSignedAt(OffsetDateTime.now().minusMonths(5).plusMinutes(12))
                    .tenantSignedIp("127.0.0.1")
                    .build());
            activeContracts.add(c);

            contractMemberRepository.save(ContractMember.builder()
                    .contractId(c.getId())
                    .fullName(t.getFullName())
                    .phone(t.getPhone())
                    .identityNumber(t.getIdentityNumber())
                    .isPrimaryTenant(true)
                    .moveInDate(start)
                    .isActive(true)
                    .build());

            if (i % 2 == 0) {
                contractMemberRepository.save(ContractMember.builder()
                        .contractId(c.getId())
                        .fullName("Bạn ở cùng " + t.getFullName().split(" ")[0])
                        .phone(String.format("09771110%02d", i + 1))
                        .isPrimaryTenant(false)
                        .moveInDate(start)
                        .isActive(true)
                        .build());
            }
        }

        // 1 PENDING_SIGNATURES contract on a holding room so user can test Canvas E-Signature immediately!
        if (!holdingRooms.isEmpty()) {
            Room hr = holdingRooms.get(0);
            User t = tenants.get(tenants.size() - 1);
            Contract pendingContract = contractRepository.save(Contract.builder()
                    .contractCode(String.format("HD-%d%02d-2099", today.getYear(), today.getMonthValue()))
                    .buildingId(hr.getBuildingId())
                    .roomId(hr.getId())
                    .tenantUserId(t.getId())
                    .landlordUserId(owner.getId())
                    .status(ContractStatus.PENDING_SIGNATURES)
                    .startDate(today)
                    .endDate(today.plusMonths(12))
                    .monthlyRent(hr.getBaseRent())
                    .depositAmount(hr.getDefaultDeposit())
                    .holdDepositDeducted(new BigDecimal("500000.00"))
                    .depositRemainingDue(hr.getDefaultDeposit().subtract(new BigDecimal("500000.00")))
                    .paymentDay(5)
                    .termsNotes("Hợp đồng mẫu chờ Chủ trọ và Khách thuê ký điện tử trên trình duyệt.")
                    .build());
            contractMemberRepository.save(ContractMember.builder()
                    .contractId(pendingContract.getId())
                    .fullName(t.getFullName())
                    .phone(t.getPhone())
                    .isPrimaryTenant(true)
                    .moveInDate(today)
                    .isActive(true)
                    .build());
        }

        // 8. METER READINGS (2 months x 12 rooms = 24), INVOICES (6 months history for Recharts!), PAYMENTS & EXPENSES
        YearMonth currentYm = YearMonth.now();
        Map<java.util.UUID, Building> buildingMap = Map.of(
                b1.getId(), b1, b2.getId(), b2, b3.getId(), b3, b4.getId(), b4
        );
        Map<java.util.UUID, ServiceConfig> elecMap = Map.of(
                b1.getId(), elecConfigs.get(0), b2.getId(), elecConfigs.get(1),
                b3.getId(), elecConfigs.get(2), b4.getId(), elecConfigs.get(3)
        );
        Map<java.util.UUID, ServiceConfig> waterMap = Map.of(
                b1.getId(), waterConfigs.get(0), b2.getId(), waterConfigs.get(1),
                b3.getId(), waterConfigs.get(2), b4.getId(), waterConfigs.get(3)
        );

        int invSeq = 1000;
        for (int monthOffset = 5; monthOffset >= 0; monthOffset--) {
            YearMonth ym = currentYm.minusMonths(monthOffset);
            String ymStr = ym.toString();

            // Monthly building expenses (4 per month x 6 months = 24 expenses)
            for (int bi = 0; bi < buildings.size(); bi++) {
                Building b = buildings.get(bi);
                ExpenseCategory cat = switch ((monthOffset + bi) % 5) {
                    case 0 -> ExpenseCategory.ELECTRICITY_MAIN;
                    case 1 -> ExpenseCategory.WATER_MAIN;
                    case 2 -> ExpenseCategory.CLEANING;
                    case 3 -> ExpenseCategory.REPAIR;
                    default -> ExpenseCategory.STAFF_SALARY;
                };
                String expTitle = switch (cat) {
                    case ELECTRICITY_MAIN -> "Hóa đơn điện tổng EVN kỳ " + ymStr;
                    case WATER_MAIN -> "Hóa đơn nước tổng kỳ " + ymStr;
                    case CLEANING -> "Phí vệ sinh hành lang & thu gom rác " + ymStr;
                    case REPAIR -> "Bảo trì thiết bị & sửa chữa định kỳ " + ymStr;
                    default -> "Chi phí quản lý vận hành " + ymStr;
                };
                BigDecimal expAmount = new BigDecimal(1_400_000 + (bi * 350_000) + ((monthOffset % 3) * 280_000))
                        .setScale(2, RoundingMode.HALF_UP);
                buildingExpenseRepository.save(BuildingExpense.builder()
                        .buildingId(b.getId())
                        .category(cat)
                        .title(expTitle)
                        .amount(expAmount)
                        .expenseDate(ym.atDay(Math.min(12 + bi * 2, ym.lengthOfMonth())))
                        .recordedBy(owner.getId())
                        .notes("Chi phí vận hành định kỳ tháng " + ymStr)
                        .build());
            }

            // Invoices for active contracts (seed 6 contracts per past month, all 12 for current month)
            int limit = monthOffset == 0 ? activeContracts.size() : Math.min(6, activeContracts.size());
            for (int ci = 0; ci < limit; ci++) {
                Contract c = activeContracts.get(ci);
                Building b = buildingMap.get(c.getBuildingId());
                Room r = occupiedRooms.get(ci);

                // Seed meter readings for last 2 months
                BigDecimal elecUsage = new BigDecimal(75 + (ci * 11) + (monthOffset * 6));
                BigDecimal waterUsage = new BigDecimal(6 + (ci % 5));
                MeterReading elecReading = null;
                if (monthOffset <= 1) {
                    BigDecimal prevE = new BigDecimal(1200 + ci * 80 - monthOffset * 90);
                    elecReading = meterReadingRepository.save(MeterReading.builder()
                            .buildingId(b.getId())
                            .roomId(r.getId())
                            .serviceConfigId(elecMap.get(b.getId()).getId())
                            .billingMonth(ymStr)
                            .previousIndex(prevE)
                            .currentIndex(prevE.add(elecUsage))
                            .usageAmount(elecUsage)
                            .photoKey("seed/meters/elec-sample.jpg")
                            .recordedBy(owner.getId())
                            .recordedAt(ym.atDay(2).atStartOfDay().atOffset(ZoneOffset.ofHours(7)))
                            .notes("Chốt định kỳ")
                            .build());
                }

                BigDecimal elecCost = elecUsage.multiply(new BigDecimal("3800")).setScale(2, RoundingMode.HALF_UP);
                BigDecimal waterCost = waterUsage.multiply(new BigDecimal("18000")).setScale(2, RoundingMode.HALF_UP);
                BigDecimal internetCost = new BigDecimal("120000.00");
                BigDecimal subtotal = c.getMonthlyRent().add(elecCost).add(waterCost).add(internetCost)
                        .setScale(2, RoundingMode.HALF_UP);

                InvoiceStatus invStatus;
                BigDecimal paidAmount;
                if (monthOffset > 0) {
                    invStatus = InvoiceStatus.PAID;
                    paidAmount = subtotal;
                } else if (ci < 6) {
                    invStatus = InvoiceStatus.PAID;
                    paidAmount = subtotal;
                } else if (ci < 8) {
                    invStatus = InvoiceStatus.PARTIALLY_PAID;
                    paidAmount = new BigDecimal("2000000.00");
                } else if (ci < 10) {
                    invStatus = InvoiceStatus.ISSUED;
                    paidAmount = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
                } else {
                    invStatus = InvoiceStatus.OVERDUE;
                    paidAmount = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
                }

                String invCode = "INV-" + ymStr.replace("-", "") + "-" + (++invSeq);
                String qrUrl = vietQrGenerator.buildVietQrUrl(b, subtotal.subtract(paidAmount).max(BigDecimal.ZERO),
                        b.getCode() + " " + r.getRoomNumber() + " " + ymStr + " " + invCode);

                LocalDate issueDate = ym.atDay(1);
                LocalDate dueDate = invStatus == InvoiceStatus.OVERDUE ? today.minusDays(4) : ym.atDay(6);
                OffsetDateTime paidAt = paidAmount.compareTo(BigDecimal.ZERO) > 0
                        ? ym.atDay(Math.min(5 + (ci % 4), ym.lengthOfMonth())).atTime(10, 30).atOffset(ZoneOffset.ofHours(7))
                        : null;

                Invoice inv = invoiceRepository.save(Invoice.builder()
                        .invoiceCode(invCode)
                        .buildingId(b.getId())
                        .roomId(r.getId())
                        .contractId(c.getId())
                        .tenantUserId(c.getTenantUserId())
                        .billingMonth(ymStr)
                        .issueDate(issueDate)
                        .dueDate(dueDate)
                        .subtotalAmount(subtotal)
                        .adjustmentAmount(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP))
                        .totalAmount(subtotal)
                        .paidAmount(paidAmount)
                        .status(invStatus)
                        .vietqrContent(qrUrl)
                        .issuedAt(issueDate.atTime(9, 0).atOffset(ZoneOffset.ofHours(7)))
                        .paidAt(paidAt)
                        .build());

                invoiceItemRepository.saveAll(List.of(
                        InvoiceItem.builder().invoiceId(inv.getId()).itemType(InvoiceItemType.RENT)
                                .description("Tiền thuê phòng tháng " + ymStr).quantity(BigDecimal.ONE)
                                .unitLabel("tháng").unitPriceSnapshot(c.getMonthlyRent()).amount(c.getMonthlyRent()).build(),
                        InvoiceItem.builder().invoiceId(inv.getId()).itemType(InvoiceItemType.ELECTRICITY)
                                .description("Tiền điện tháng " + ymStr).quantity(elecUsage)
                                .unitLabel("kWh").unitPriceSnapshot(new BigDecimal("3800.00")).amount(elecCost)
                                .meterReadingId(elecReading != null ? elecReading.getId() : null).build(),
                        InvoiceItem.builder().invoiceId(inv.getId()).itemType(InvoiceItemType.WATER)
                                .description("Tiền nước tháng " + ymStr).quantity(waterUsage)
                                .unitLabel("m³").unitPriceSnapshot(new BigDecimal("18000.00")).amount(waterCost).build(),
                        InvoiceItem.builder().invoiceId(inv.getId()).itemType(InvoiceItemType.SERVICE)
                                .description("Internet Wi-Fi 6 tốc độ cao").quantity(BigDecimal.ONE)
                                .unitLabel("phòng/tháng").unitPriceSnapshot(internetCost).amount(internetCost).build()
                ));

                if (paidAmount.compareTo(BigDecimal.ZERO) > 0) {
                    paymentTransactionRepository.save(PaymentTransaction.builder()
                            .invoiceId(inv.getId())
                            .buildingId(b.getId())
                            .amount(paidAmount)
                            .paymentMethod(ci % 2 == 0 ? PaymentMethod.VIETQR : PaymentMethod.BANK_TRANSFER)
                            .transactionRef("FT" + ymStr.replace("-", "") + invSeq)
                            .paidAt(paidAt)
                            .recordedBy(owner.getId())
                            .notes("Khách chuyển khoản đúng hạn")
                            .build());
                }
            }
        }

        // 9. MAINTENANCE TICKETS (10)
        String[][] ticketData = {
                {"Máy lạnh chảy nước nhẹ", "APPLIANCE", "HIGH", "OPEN"},
                {"Đèn hành lang tầng 2 chập chờn", "ELECTRICAL", "MEDIUM", "IN_PROGRESS"},
                {"Vòi sen nhà tắm bị rò rỉ nước", "PLUMBING", "HIGH", "OPEN"},
                {"Wi-Fi phòng yếu vào buổi tối", "INTERNET", "MEDIUM", "IN_PROGRESS"},
                {"Ổ khóa cửa chính hơi kẹt", "STRUCTURAL", "URGENT", "OPEN"},
                {"Bình nóng lạnh lâu nóng", "APPLIANCE", "MEDIUM", "RESOLVED"},
                {"Bồn rửa chén thoát nước chậm", "PLUMBING", "LOW", "RESOLVED"},
                {"Thay bóng đèn LED bàn học", "ELECTRICAL", "LOW", "CLOSED"},
                {"Kiểm tra định kỳ máy giặt tầng 3", "APPLIANCE", "LOW", "CLOSED"},
                {"Cửa sổ ban công cần tra dầu bản lề", "STRUCTURAL", "LOW", "RESOLVED"}
        };
        for (int i = 0; i < ticketData.length && i < activeContracts.size(); i++) {
            Contract c = activeContracts.get(i);
            MaintenanceStatus st = MaintenanceStatus.valueOf(ticketData[i][3]);
            maintenanceTicketRepository.save(MaintenanceTicket.builder()
                    .buildingId(c.getBuildingId())
                    .roomId(c.getRoomId())
                    .contractId(c.getId())
                    .reportedBy(c.getTenantUserId())
                    .assignedTo(st != MaintenanceStatus.OPEN ? owner.getId() : null)
                    .title(ticketData[i][0])
                    .description("Khách thuê báo sự cố cần hỗ trợ kiểm tra sớm: " + ticketData[i][0])
                    .category(MaintenanceCategory.valueOf(ticketData[i][1]))
                    .priority(MaintenancePriority.valueOf(ticketData[i][2]))
                    .status(st)
                    .estimatedCost(new BigDecimal(200_000 + i * 50_000))
                    .actualCost(st == MaintenanceStatus.RESOLVED || st == MaintenanceStatus.CLOSED
                            ? new BigDecimal(180_000 + i * 40_000) : BigDecimal.ZERO)
                    .resolutionNotes(st == MaintenanceStatus.RESOLVED || st == MaintenanceStatus.CLOSED
                            ? "Kỹ thuật viên đã khắc phục hoàn tất và bàn giao." : null)
                    .resolvedAt(st == MaintenanceStatus.RESOLVED || st == MaintenanceStatus.CLOSED
                            ? OffsetDateTime.now().minusDays(2) : null)
                    .build());
        }

        // 10. IN-APP NOTIFICATIONS (12)
        for (int i = 0; i < Math.min(6, tenants.size()); i++) {
            notificationRepository.save(InAppNotification.builder()
                    .userId(tenants.get(i).getId())
                    .type(NotificationType.INVOICE_ISSUED)
                    .title("Hóa đơn tiền phòng kỳ " + currentYm)
                    .content("Hóa đơn tháng " + currentYm + " đã sẵn sàng. Vui lòng kiểm tra chỉ số điện nước và quét mã VietQR để thanh toán.")
                    .referenceType("INVOICE")
                    .isRead(i < 2)
                    .build());
            notificationRepository.save(InAppNotification.builder()
                    .userId(owner.getId())
                    .type(i % 2 == 0 ? NotificationType.BOOKING_CREATED : NotificationType.PAYMENT_RECEIVED)
                    .title(i % 2 == 0 ? "Yêu cầu đặt xem phòng mới" : "Đã ghi nhận thanh toán phòng " + occupiedRooms.get(i).getRoomNumber())
                    .content(i % 2 == 0
                            ? "Khách " + guestNames[i] + " vừa gửi yêu cầu xem/giữ chỗ phòng."
                            : "Khách " + tenants.get(i).getFullName() + " đã hoàn tất thanh toán kỳ " + currentYm + ".")
                    .isRead(i < 3)
                    .build());
        }

        log.info("DevDataSeeder completed successfully! Demo login: owner@rentflow.vn / 12345678 (and tenant1..12@rentflow.vn / 12345678)");
    }
}
