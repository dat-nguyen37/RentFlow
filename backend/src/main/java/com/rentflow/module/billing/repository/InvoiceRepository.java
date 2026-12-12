package com.rentflow.module.billing.repository;

import com.rentflow.module.billing.domain.Invoice;
import com.rentflow.module.billing.domain.InvoiceStatus;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InvoiceRepository extends JpaRepository<Invoice, UUID> {

    List<Invoice> findByBuildingIdInOrderByBillingMonthDescCreatedAtDesc(Collection<UUID> buildingIds);

    List<Invoice> findByBuildingIdOrderByBillingMonthDescCreatedAtDesc(UUID buildingId);

    List<Invoice> findByBuildingIdAndBillingMonthAndStatus(
            UUID buildingId,
            String billingMonth,
            InvoiceStatus status
    );

    List<Invoice> findByTenantUserIdOrderByBillingMonthDescCreatedAtDesc(UUID tenantUserId);

    boolean existsByContractIdAndBillingMonth(UUID contractId, String billingMonth);

    boolean existsByInvoiceCode(String invoiceCode);
}
