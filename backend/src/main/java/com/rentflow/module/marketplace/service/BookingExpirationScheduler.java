package com.rentflow.module.marketplace.service;

import java.time.Duration;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Periodically scans for expired HOLD_DEPOSIT bookings and releases HOLDING rooms back to AVAILABLE.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BookingExpirationScheduler {

    private static final Duration CRON_LOCK_TTL = Duration.ofSeconds(50);

    private final BookingService bookingService;
    private final BookingLockService bookingLockService;

    @Scheduled(fixedDelayString = "${app.booking.expiration-check-ms:60000}")
    public void expireOverdueHoldBookings() {
        String token = UUID.randomUUID().toString();
        if (!bookingLockService.tryAcquireCronLock(token, CRON_LOCK_TTL)) {
            return;
        }
        try {
            int released = bookingService.releaseExpiredHoldBookings();
            if (released > 0) {
                log.info("BookingExpirationScheduler expired {} overdue hold-deposit booking(s) and released rooms", released);
            }
        } catch (Exception ex) {
            log.error("Error while expiring overdue hold-deposit bookings", ex);
        } finally {
            bookingLockService.releaseCronLock(token);
        }
    }
}
