package com.rentflow.module.billing.domain;

import com.rentflow.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "meter_readings")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MeterReading extends BaseEntity {

    @Column(name = "building_id", nullable = false)
    private UUID buildingId;

    @Column(name = "room_id", nullable = false)
    private UUID roomId;

    @Column(name = "service_config_id", nullable = false)
    private UUID serviceConfigId;

    @Column(name = "billing_month", nullable = false, length = 7)
    private String billingMonth;

    @Column(name = "previous_index", nullable = false, precision = 12, scale = 2)
    private BigDecimal previousIndex;

    @Column(name = "current_index", nullable = false, precision = 12, scale = 2)
    private BigDecimal currentIndex;

    @Column(name = "usage_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal usageAmount;

    @Column(name = "photo_key", nullable = false, length = 500)
    private String photoKey;

    @Column(name = "recorded_by", nullable = false)
    private UUID recordedBy;

    @Column(name = "recorded_at", nullable = false)
    @Builder.Default
    private OffsetDateTime recordedAt = OffsetDateTime.now();

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;
}
