package com.paymentlab.notification.api;

import com.paymentlab.notification.domain.NotificationRecord;
import com.paymentlab.notification.event.PaymentEventType;
import java.time.Instant;
import java.util.UUID;

public record NotificationResponse(
        UUID id,
        UUID eventId,
        PaymentEventType eventType,
        UUID paymentId,
        UUID merchantId,
        String message,
        Instant eventTimestamp,
        Instant recordedAt) {

    public static NotificationResponse from(NotificationRecord record) {
        return new NotificationResponse(
                record.getId(),
                record.getEventId(),
                record.getEventType(),
                record.getPaymentId(),
                record.getMerchantId(),
                record.getMessage(),
                record.getEventTimestamp(),
                record.getRecordedAt());
    }
}
