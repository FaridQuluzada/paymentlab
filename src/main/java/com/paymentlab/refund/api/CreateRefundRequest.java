package com.paymentlab.refund.api;

import com.paymentlab.common.money.MonetaryAmounts;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record CreateRefundRequest(
        @Schema(description = "Amount to refund. When omitted, the full remaining refundable amount is refunded.")
        @Positive
        @Digits(integer = MonetaryAmounts.INTEGER_DIGITS, fraction = MonetaryAmounts.SCALE)
        BigDecimal amount,
        @Size(max = 255) String reason) {
}
