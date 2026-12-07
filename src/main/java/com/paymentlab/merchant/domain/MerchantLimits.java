package com.paymentlab.merchant.domain;

import com.paymentlab.common.money.MonetaryAmounts;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.math.BigDecimal;

@Embeddable
public record MerchantLimits(
        @Column(name = "per_transaction_limit", nullable = false, precision = 19, scale = 2)
        BigDecimal perTransactionLimit,
        @Column(name = "daily_limit", nullable = false, precision = 19, scale = 2)
        BigDecimal dailyLimit,
        @Column(name = "min_transaction_amount", nullable = false, precision = 19, scale = 2)
        BigDecimal minTransactionAmount) {

    public MerchantLimits {
        if (perTransactionLimit.signum() <= 0 || dailyLimit.signum() <= 0) {
            throw new IllegalArgumentException("Merchant limits must be positive");
        }
        if (minTransactionAmount.signum() < 0) {
            throw new IllegalArgumentException("Minimum transaction amount must not be negative");
        }
        if (MonetaryAmounts.isGreaterThan(perTransactionLimit, dailyLimit)) {
            throw new IllegalArgumentException("Per-transaction limit must not exceed the daily limit");
        }
        if (MonetaryAmounts.isGreaterThan(minTransactionAmount, perTransactionLimit)) {
            throw new IllegalArgumentException("Minimum transaction amount must not exceed the per-transaction limit");
        }
    }
}
