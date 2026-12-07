package com.paymentlab.notification.application;

import com.paymentlab.notification.domain.NotificationRecord;
import com.paymentlab.notification.domain.NotificationRecordRepository;
import com.paymentlab.notification.event.PaymentEvent;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRecordRepository notificationRecordRepository;
    private final Clock clock;

    public NotificationService(NotificationRecordRepository notificationRecordRepository, Clock clock) {
        this.notificationRecordRepository = notificationRecordRepository;
        this.clock = clock;
    }

    @Transactional
    public NotificationRecord record(PaymentEvent event) {
        NotificationRecord record = notificationRecordRepository.save(new NotificationRecord(
                event.eventId(),
                event.eventType(),
                event.aggregateId(),
                event.merchantId(),
                describe(event),
                event.timestamp(),
                clock.instant()));
        log.info("Simulated notification recorded: type={} paymentId={} merchantId={}", event.eventType(),
                event.aggregateId(), event.merchantId());
        return record;
    }

    @Transactional(readOnly = true)
    public List<NotificationRecord> findByPayment(UUID paymentId) {
        return notificationRecordRepository.findByPaymentIdOrderByEventTimestampAscRecordedAtAsc(paymentId);
    }

    private static String describe(PaymentEvent event) {
        Map<String, String> attributes = event.attributes();
        String money = attributes.getOrDefault("amount", "?") + " " + attributes.getOrDefault("currency", "");
        return switch (event.eventType()) {
            case PAYMENT_AUTHORIZED -> "Payment of " + money.strip() + " was authorized";
            case PAYMENT_CAPTURED -> "Payment of " + money.strip() + " was captured";
            case PAYMENT_CANCELLED -> "Payment of " + money.strip() + " was cancelled";
            case PAYMENT_DECLINED -> "Payment of " + money.strip() + " was declined: "
                    + attributes.getOrDefault("declineCode", "UNKNOWN");
            case PAYMENT_REFUNDED -> "Refund of " + attributes.getOrDefault("refundAmount", "?") + " "
                    + attributes.getOrDefault("currency", "") + " was issued";
        };
    }
}
