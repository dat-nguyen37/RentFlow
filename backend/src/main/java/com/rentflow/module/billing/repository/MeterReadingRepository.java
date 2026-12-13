package com.rentflow.module.billing.repository;

import com.rentflow.module.billing.domain.MeterReading;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MeterReadingRepository extends JpaRepository<MeterReading, UUID> {

    List<MeterReading> findByBuildingIdAndBillingMonthOrderByRecordedAtDesc(UUID buildingId, String billingMonth);

    List<MeterReading> findByBuildingIdOrderByBillingMonthDescRecordedAtDesc(UUID buildingId);

    List<MeterReading> findByRoomIdAndBillingMonth(UUID roomId, String billingMonth);

    List<MeterReading> findByRoomIdInAndBillingMonthOrderByRecordedAtDesc(Collection<UUID> roomIds, String billingMonth);

    List<MeterReading> findByRoomIdInOrderByBillingMonthDescRecordedAtDesc(Collection<UUID> roomIds);

    Optional<MeterReading> findByRoomIdAndServiceConfigIdAndBillingMonth(
            UUID roomId,
            UUID serviceConfigId,
            String billingMonth
    );

    Optional<MeterReading> findFirstByRoomIdAndServiceConfigIdAndBillingMonthLessThanOrderByBillingMonthDesc(
            UUID roomId,
            UUID serviceConfigId,
            String billingMonth
    );
}
