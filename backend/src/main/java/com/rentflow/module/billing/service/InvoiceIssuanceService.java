package com.rentflow.module.billing.service;

import com.rentflow.common.exception.BusinessException;
import com.rentflow.common.exception.ErrorCode;
import com.rentflow.infrastructure.metrics.RentFlowMetrics;
import com.rentflow.module.billing.domain.Invoice;
import com.rentflow.module.billing.domain.InvoiceStatus;
import com.rentflow.module.billing.dto.InvoiceResponse;
import com.rentflow.module.billing.event.InvoiceIssuedEvent;
import com.rentflow.module.billing.repository.InvoiceRepository;
import com.rentflow.module.building.domain.Building;
import com.rentflow.module.building.domain.Room;
import com.rentflow.module.building.repository.BuildingRepository;
import com.rentflow.module.building.repository.RoomRepository;
import com.rentflow.module.building.service.BuildingAccessService;
import com.rentflow.security.UserPrincipal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class InvoiceIssuanceService {

    private final InvoiceRepository invoiceRepository;
    private final BuildingRepository buildingRepository;
    private final RoomRepository roomRepository;
    private final BuildingAccessService buildingAccessService;
    private final InvoiceCalculationService invoiceCalculationService;
    private final VietQrGenerator vietQrGenerator;
    private final ApplicationEventPublisher eventPublisher;
    private final RentFlowMetrics rentFlowMetrics;

    @Transactional
    public InvoiceResponse issueInvoice(UUID invoiceId, UserPrincipal principal) {
        Invoice invoice = invoiceCalculationService.requireInvoiceForManage(invoiceId, principal);
        if (invoice.getStatus() != InvoiceStatus.DRAFT) {
            throw new BusinessException(
                    ErrorCode.INVALID_REQUEST,
                    "Chỉ có thể phát hành hóa đơn đang ở trạng thái Nháp (DRAFT)"
            );
        }
        Invoice issued = transitionToIssued(invoice);
        eventPublisher.publishEvent(new InvoiceIssuedEvent(issued.getId()));
        return invoiceCalculationService.enrichSingleInvoice(issued);
    }

    @Transactional
    public List<InvoiceResponse> issueBatchDraftInvoices(
            UUID buildingId,
            String billingMonth,
            UserPrincipal principal
    ) {
        buildingAccessService.requireBuildingAccess(buildingId, principal);
        List<Invoice> drafts = invoiceRepository.findByBuildingIdAndBillingMonthAndStatus(
                buildingId, billingMonth, InvoiceStatus.DRAFT
        );
        List<InvoiceResponse> issuedList = new ArrayList<>();
        for (Invoice draft : drafts) {
            Invoice issued = transitionToIssued(draft);
            eventPublisher.publishEvent(new InvoiceIssuedEvent(issued.getId()));
            issuedList.add(invoiceCalculationService.enrichSingleInvoice(issued));
        }
        return issuedList;
    }

    private Invoice transitionToIssued(Invoice invoice) {
        Building building = buildingRepository.findById(invoice.getBuildingId()).orElse(null);
        Room room = roomRepository.findById(invoice.getRoomId()).orElse(null);

        invoice.setStatus(InvoiceStatus.ISSUED);
        invoice.setIssueDate(LocalDate.now());
        if (building != null) {
            invoice.setDueDate(LocalDate.now().plusDays(building.getPaymentDueDays()));
        }
        invoice.setIssuedAt(OffsetDateTime.now());

        String transferNote = invoiceCalculationService.buildTransferContent(invoice, building, room);
        invoice.setVietqrContent(vietQrGenerator.buildVietQrUrl(building, invoice.getTotalAmount(), transferNote));

        Invoice saved = invoiceRepository.save(invoice);
        rentFlowMetrics.recordInvoiceIssued();
        return saved;
    }
}
