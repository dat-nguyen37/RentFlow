package com.rentflow.module.billing.service;

import com.rentflow.module.building.domain.Building;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import org.springframework.stereotype.Component;

/**
 * Generates dynamic VietQR QuickLink image URLs (img.vietqr.io) and transfer descriptions
 * for invoices based on a Building's configured bank account.
 */
@Component
public class VietQrGenerator {

    public String buildVietQrUrl(Building building, BigDecimal amount, String transferDescription) {
        if (building == null
                || building.getBankCode() == null || building.getBankCode().isBlank()
                || building.getBankAccountNumber() == null || building.getBankAccountNumber().isBlank()) {
            return null;
        }
        String bankCode = building.getBankCode().trim().toUpperCase();
        String accountNo = building.getBankAccountNumber().trim().replaceAll("\\s+", "");
        long roundedAmount = amount != null
                ? amount.max(BigDecimal.ZERO).setScale(0, RoundingMode.HALF_UP).longValue()
                : 0L;

        String encodedInfo = URLEncoder.encode(transferDescription, StandardCharsets.UTF_8);
        StringBuilder sb = new StringBuilder();
        sb.append("https://img.vietqr.io/image/")
                .append(bankCode)
                .append("-")
                .append(accountNo)
                .append("-compact2.png?amount=")
                .append(roundedAmount)
                .append("&addInfo=")
                .append(encodedInfo);

        if (building.getBankAccountName() != null && !building.getBankAccountName().isBlank()) {
            sb.append("&accountName=")
                    .append(URLEncoder.encode(building.getBankAccountName().trim(), StandardCharsets.UTF_8));
        }
        return sb.toString();
    }
}
