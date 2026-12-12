package com.rentflow.infrastructure.metrics;

import com.rentflow.module.marketplace.domain.BookingType;
import com.rentflow.module.payment.domain.PaymentMethod;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

/**
 * Custom Micrometer business counters exported to Prometheus (/actuator/prometheus)
 * and visualized in Grafana dashboards.
 */
@Component
public class RentFlowMetrics {

    private final MeterRegistry meterRegistry;
    private final Counter contractsActivatedCounter;
    private final Counter invoicesIssuedCounter;

    public RentFlowMetrics(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
        this.contractsActivatedCounter = Counter.builder("rentflow_contracts_activated_total")
                .description("Total electronic contracts signed by both parties and activated")
                .register(meterRegistry);
        this.invoicesIssuedCounter = Counter.builder("rentflow_invoices_issued_total")
                .description("Total VietQR invoices issued to tenants")
                .register(meterRegistry);
    }

    public void recordBookingCreated(BookingType bookingType) {
        Counter.builder("rentflow_bookings_created_total")
                .description("Total public room bookings created")
                .tag("type", bookingType != null ? bookingType.name() : "UNKNOWN")
                .register(meterRegistry)
                .increment();
    }

    public void recordContractActivated() {
        contractsActivatedCounter.increment();
    }

    public void recordInvoiceIssued() {
        invoicesIssuedCounter.increment();
    }

    public void recordPaymentRecorded(PaymentMethod method) {
        Counter.builder("rentflow_payments_recorded_total")
                .description("Total invoice payments recorded")
                .tag("method", method != null ? method.name() : "UNKNOWN")
                .register(meterRegistry)
                .increment();
    }
}
