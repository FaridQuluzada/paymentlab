package com.paymentlab.payment.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.paymentlab.payment.domain.Payment;
import com.paymentlab.payment.domain.PaymentStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record PaymentResponse(
        UUID id,
        UUID merchantId,
        BigDecimal amount,
        String currency,
        PaymentStatus status,
        String description,
        BigDecimal refundedAmount,
        BigDecimal refundableAmount,
        String declineCode,
        String providerReference,
        Instant createdAt,
        Instant updatedAt,
        Instant capturedAt,
        Instant cancelledAt) {

    public static PaymentResponse from(Payment payment) {
        return new PaymentResponse(
                payment.getId(),
                payment.getMerchantId(),
                payment.getAmount(),
                payment.getCurrency(),
                payment.getStatus(),
                payment.getDescription(),
                payment.getRefundedAmount(),
                payment.refundableAmount(),
                payment.getDeclineCode(),
                payment.getProviderReference(),
                payment.getCreatedAt(),
                payment.getUpdatedAt(),
                payment.getCapturedAt(),
                payment.getCancelledAt());
    }
}
