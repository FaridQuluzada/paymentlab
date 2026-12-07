package com.paymentlab.merchant.api;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.paymentlab.common.money.CurrencyCode;
import com.paymentlab.common.money.MonetaryAmounts;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.Set;

public record RegisterMerchantRequest(
        @NotBlank @Size(max = 120) String name,
        @NotEmpty Set<@NotNull @CurrencyCode String> supportedCurrencies,
        @NotNull @Positive
        @Digits(integer = MonetaryAmounts.INTEGER_DIGITS, fraction = MonetaryAmounts.SCALE)
        BigDecimal perTransactionLimit,
        @NotNull @Positive
        @Digits(integer = MonetaryAmounts.INTEGER_DIGITS, fraction = MonetaryAmounts.SCALE)
        BigDecimal dailyLimit,
        @DecimalMin("0.00")
        @Digits(integer = MonetaryAmounts.INTEGER_DIGITS, fraction = MonetaryAmounts.SCALE)
        BigDecimal minTransactionAmount,
        Boolean descriptionRequired,
        Boolean partialRefundsAllowed,
        Boolean highValueAllowed) {

    public RegisterMerchantRequest {
        minTransactionAmount = minTransactionAmount == null ? BigDecimal.ZERO : minTransactionAmount;
        descriptionRequired = descriptionRequired != null && descriptionRequired;
        partialRefundsAllowed = partialRefundsAllowed == null || partialRefundsAllowed;
        highValueAllowed = highValueAllowed != null && highValueAllowed;
    }

    @JsonIgnore
    @Schema(hidden = true)
    @AssertTrue(message = "perTransactionLimit must not exceed dailyLimit")
    public boolean isPerTransactionLimitWithinDailyLimit() {
        return perTransactionLimit == null || dailyLimit == null || perTransactionLimit.compareTo(dailyLimit) <= 0;
    }

    @JsonIgnore
    @Schema(hidden = true)
    @AssertTrue(message = "minTransactionAmount must not exceed perTransactionLimit")
    public boolean isMinTransactionAmountWithinLimit() {
        return perTransactionLimit == null || minTransactionAmount.compareTo(perTransactionLimit) <= 0;
    }
}
