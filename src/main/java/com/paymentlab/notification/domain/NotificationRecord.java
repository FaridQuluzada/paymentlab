package com.paymentlab.notification.domain;

import com.paymentlab.notification.event.PaymentEventType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "notification_records")
public class NotificationRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "event_id", nullable = false, updatable = false)
    private UUID eventId;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false, updatable = false, length = 32)
    private PaymentEventType eventType;

    @Column(name = "payment_id", nullable = false, updatable = false)
    private UUID paymentId;

    @Column(name = "merchant_id", nullable = false, updatable = false)
    private UUID merchantId;

    @Column(nullable = false, updatable = false, length = 255)
    private String message;

    @Column(name = "event_timestamp", nullable = false, updatable = false)
    private Instant eventTimestamp;

    @Column(name = "recorded_at", nullable = false, updatable = false)
    private Instant recordedAt;

    protected NotificationRecord() {
    }

    public NotificationRecord(UUID eventId, PaymentEventType eventType, UUID paymentId, UUID merchantId,
            String message, Instant eventTimestamp, Instant recordedAt) {
        this.eventId = eventId;
        this.eventType = eventType;
        this.paymentId = paymentId;
        this.merchantId = merchantId;
        this.message = message;
        this.eventTimestamp = eventTimestamp;
        this.recordedAt = recordedAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getEventId() {
        return eventId;
    }

    public PaymentEventType getEventType() {
        return eventType;
    }

    public UUID getPaymentId() {
        return paymentId;
    }

    public UUID getMerchantId() {
        return merchantId;
    }

    public String getMessage() {
        return message;
    }

    public Instant getEventTimestamp() {
        return eventTimestamp;
    }

    public Instant getRecordedAt() {
        return recordedAt;
    }
}
