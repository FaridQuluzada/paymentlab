package com.paymentlab.payment.api;

import com.paymentlab.common.money.CurrencyCode;
import com.paymentlab.common.money.MonetaryAmounts;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.UUID;

public record CreatePaymentRequest(
        @NotNull UUID merchantId,
        @NotNull @Positive
        @Digits(integer = MonetaryAmounts.INTEGER_DIGITS, fraction = MonetaryAmounts.SCALE)
        BigDecimal amount,
        @NotBlank @CurrencyCode String currency,
        @Size(max = 255) String description) {
}
