package com.rentflow.module.payment.domain;

import com.rentflow.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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
@Table(name = "payment_transactions")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentTransaction extends BaseEntity {

    @Column(name = "invoice_id", nullable = false)
    private UUID invoiceId;

    @Column(name = "building_id", nullable = false)
    private UUID buildingId;

    @Column(name = "amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", nullable = false, length = 30)
    private PaymentMethod paymentMethod;

    @Column(name = "transaction_ref", length = 150)
    private String transactionRef;

    @Column(name = "paid_at", nullable = false)
    @Builder.Default
    private OffsetDateTime paidAt = OffsetDateTime.now();

    @Column(name = "recorded_by", nullable = false)
    private UUID recordedBy;

    @Column(name = "proof_image_key", length = 500)
    private String proofImageKey;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;
}
