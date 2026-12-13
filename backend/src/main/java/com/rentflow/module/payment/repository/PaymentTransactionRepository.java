package com.rentflow.module.payment.repository;

import com.rentflow.module.payment.domain.PaymentTransaction;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, UUID> {

    List<PaymentTransaction> findByInvoiceIdOrderByPaidAtDesc(UUID invoiceId);

    List<PaymentTransaction> findByBuildingIdInAndPaidAtBetweenOrderByPaidAtDesc(
            Collection<UUID> buildingIds,
            OffsetDateTime start,
            OffsetDateTime end
    );

    boolean existsByTransactionRef(String transactionRef);
}
