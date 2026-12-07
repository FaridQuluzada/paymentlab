package com.paymentlab.refund.api;

import com.paymentlab.refund.domain.Refund;
import com.paymentlab.refund.domain.RefundType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record RefundResponse(
        UUID id,
        UUID paymentId,
        BigDecimal amount,
        String currency,
        RefundType type,
        String reason,
        Instant createdAt) {

    public static RefundResponse from(Refund refund) {
        return new RefundResponse(
                refund.getId(),
                refund.getPaymentId(),
                refund.getAmount(),
                refund.getCurrency(),
                refund.getType(),
                refund.getReason(),
                refund.getCreatedAt());
    }
}
