package com.rentflow.module.billing.repository;

import com.rentflow.module.billing.domain.InvoiceItem;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InvoiceItemRepository extends JpaRepository<InvoiceItem, UUID> {

    List<InvoiceItem> findByInvoiceIdOrderByCreatedAtAsc(UUID invoiceId);

    List<InvoiceItem> findByInvoiceIdInOrderByCreatedAtAsc(Collection<UUID> invoiceIds);
}
