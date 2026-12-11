package com.rentflow.module.building.domain;

import com.rentflow.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "room_assets")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoomAsset extends BaseEntity {

    @Column(name = "room_id", nullable = false)
    private UUID roomId;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "category", nullable = false, length = 50)
    @Builder.Default
    private String category = "FURNITURE";

    @Column(name = "quantity", nullable = false)
    @Builder.Default
    private Integer quantity = 1;

    @Enumerated(EnumType.STRING)
    @Column(name = "condition", nullable = false, length = 20)
    @Builder.Default
    private AssetCondition condition = AssetCondition.GOOD;

    @Column(name = "purchase_value", nullable = false, precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal purchaseValue = BigDecimal.ZERO;

    @Column(name = "compensation_value", nullable = false, precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal compensationValue = BigDecimal.ZERO;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;
}
