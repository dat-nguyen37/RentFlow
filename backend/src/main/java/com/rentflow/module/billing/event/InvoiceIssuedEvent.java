package com.rentflow.module.billing.event;

import java.util.UUID;

public record InvoiceIssuedEvent(UUID invoiceId) {}
