package com.rentflow.module.building.domain;

import com.rentflow.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "rooms")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Room extends BaseEntity {

    @Column(name = "building_id", nullable = false)
    private UUID buildingId;

    @Column(name = "room_number", nullable = false, length = 50)
    private String roomNumber;

    @Column(name = "floor", nullable = false)
    @Builder.Default
    private Integer floor = 1;

    @Column(name = "area_sqm", nullable = false, precision = 8, scale = 2)
    private BigDecimal areaSqm;

    @Column(name = "base_rent", nullable = false, precision = 15, scale = 2)
    private BigDecimal baseRent;

    @Column(name = "default_deposit", nullable = false, precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal defaultDeposit = BigDecimal.ZERO;

    @Column(name = "max_occupants", nullable = false)
    @Builder.Default
    private Integer maxOccupants = 2;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private RoomStatus status = RoomStatus.AVAILABLE;

    @Column(name = "is_listed", nullable = false)
    @Builder.Default
    private Boolean isListed = false;

    @Column(name = "listing_title", length = 255)
    private String listingTitle;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "amenities", nullable = false, columnDefinition = "jsonb")
    @Builder.Default
    private List<String> amenities = new ArrayList<>();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "photos", nullable = false, columnDefinition = "jsonb")
    @Builder.Default
    private List<String> photos = new ArrayList<>();

    @Version
    @Column(name = "version", nullable = false)
    private Long version;
}
