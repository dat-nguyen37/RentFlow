package com.rentflow.module.contract.domain;

import com.rentflow.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "contracts")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Contract extends BaseEntity {

    @Column(name = "contract_code", nullable = false, length = 50, unique = true)
    private String contractCode;

    @Column(name = "building_id", nullable = false)
    private UUID buildingId;

    @Column(name = "room_id", nullable = false)
    private UUID roomId;

    @Column(name = "booking_id")
    private UUID bookingId;

    @Column(name = "tenant_user_id", nullable = false)
    private UUID tenantUserId;

    @Column(name = "landlord_user_id", nullable = false)
    private UUID landlordUserId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    @Builder.Default
    private ContractStatus status = ContractStatus.PENDING_SIGNATURES;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Column(name = "monthly_rent", nullable = false, precision = 15, scale = 2)
    private BigDecimal monthlyRent;

    @Column(name = "deposit_amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal depositAmount;

    @Column(name = "hold_deposit_deducted", nullable = false, precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal holdDepositDeducted = BigDecimal.ZERO;

    @Column(name = "deposit_remaining_due", nullable = false, precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal depositRemainingDue = BigDecimal.ZERO;

    @Column(name = "payment_day", nullable = false)
    @Builder.Default
    private Integer paymentDay = 5;

    @Column(name = "terms_notes", columnDefinition = "TEXT")
    private String termsNotes;

    @Column(name = "landlord_signature_key", length = 500)
    private String landlordSignatureKey;

    @Column(name = "landlord_signed_at")
    private OffsetDateTime landlordSignedAt;

    @Column(name = "landlord_signed_ip", length = 64)
    private String landlordSignedIp;

    @Column(name = "tenant_signature_key", length = 500)
    private String tenantSignatureKey;

    @Column(name = "tenant_signed_at")
    private OffsetDateTime tenantSignedAt;

    @Column(name = "tenant_signed_ip", length = 64)
    private String tenantSignedIp;

    @Column(name = "contract_pdf_key", length = 500)
    private String contractPdfKey;

    @Column(name = "terminated_at")
    private OffsetDateTime terminatedAt;

    @Column(name = "termination_reason", columnDefinition = "TEXT")
    private String terminationReason;

    @Column(name = "asset_damage_deduction", nullable = false, precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal assetDamageDeduction = BigDecimal.ZERO;

    @Column(name = "final_utility_deduction", nullable = false, precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal finalUtilityDeduction = BigDecimal.ZERO;

    @Column(name = "deposit_refund_amount", nullable = false, precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal depositRefundAmount = BigDecimal.ZERO;

    @Column(name = "termination_pdf_key", length = 500)
    private String terminationPdfKey;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;
}
