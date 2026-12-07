package com.paymentlab.notification.event;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record PaymentEvent(
        UUID eventId,
        PaymentEventType eventType,
        Instant timestamp,
        UUID aggregateId,
        UUID merchantId,
        Map<String, String> attributes) {

    public PaymentEvent {
        attributes = attributes == null ? Map.of() : Map.copyOf(attributes);
    }
}
