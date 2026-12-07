package com.paymentlab.merchant.api;

import com.paymentlab.merchant.domain.Merchant;
import com.paymentlab.merchant.domain.MerchantStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record MerchantResponse(
        UUID id,
        String name,
        MerchantStatus status,
        Set<String> supportedCurrencies,
        BigDecimal perTransactionLimit,
        BigDecimal dailyLimit,
        BigDecimal minTransactionAmount,
        boolean descriptionRequired,
        boolean partialRefundsAllowed,
        boolean highValueAllowed,
        Instant createdAt,
        Instant updatedAt) {

    public static MerchantResponse from(Merchant merchant) {
        return new MerchantResponse(
                merchant.getId(),
                merchant.getName(),
                merchant.getStatus(),
                merchant.getSupportedCurrencies(),
                merchant.getLimits().perTransactionLimit(),
                merchant.getLimits().dailyLimit(),
                merchant.getLimits().minTransactionAmount(),
                merchant.getRules().descriptionRequired(),
                merchant.getRules().partialRefundsAllowed(),
                merchant.getRules().highValueAllowed(),
                merchant.getCreatedAt(),
                merchant.getUpdatedAt());
    }
}
