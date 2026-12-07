package com.paymentlab.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.fasterxml.jackson.databind.JsonNode;
import com.paymentlab.notification.domain.NotificationRecord;
import com.paymentlab.notification.domain.NotificationRecordRepository;
import com.paymentlab.notification.event.PaymentEventType;
import com.paymentlab.support.AbstractIntegrationTest;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class PaymentEventKafkaIntegrationTest extends AbstractIntegrationTest {

    private static final Duration TIMEOUT = Duration.ofSeconds(45);

    @Autowired
    private NotificationRecordRepository notificationRecordRepository;

    @Test
    void lifecycleEventsFlowThroughKafkaIntoNotificationRecords() throws Exception {
        UUID merchantId = registerMerchant();
        UUID paymentId = authorizeAndCapture(merchantId, "90.00");
        refund(paymentId, "30.00", 201);

        List<NotificationRecord> records = awaitRecords(paymentId, 3);

        assertThat(records).extracting(NotificationRecord::getEventType).containsExactlyInAnyOrder(
                PaymentEventType.PAYMENT_AUTHORIZED,
                PaymentEventType.PAYMENT_CAPTURED,
                PaymentEventType.PAYMENT_REFUNDED);
        assertThat(records).allSatisfy(record -> {
            assertThat(record.getPaymentId()).isEqualTo(paymentId);
            assertThat(record.getMerchantId()).isEqualTo(merchantId);
            assertThat(record.getEventId()).isNotNull();
            assertThat(record.getEventTimestamp()).isNotNull();
        });
        assertThat(records).extracting(NotificationRecord::getEventId).doesNotHaveDuplicates();
        assertThat(records).filteredOn(record -> record.getEventType() == PaymentEventType.PAYMENT_REFUNDED)
                .extracting(NotificationRecord::getMessage)
                .containsExactly("Refund of 30.00 AZN was issued");

        JsonNode viaApi = getJson("/api/payments/" + paymentId + "/notifications", 200);
        assertThat(viaApi).hasSize(3);
    }

    @Test
    void cancelledAndDeclinedPaymentsPublishTheirEvents() throws Exception {
        UUID merchantId = registerMerchant();
        UUID cancelled = id(authorize(merchantId, "15.00"));
        postJson("/api/payments/" + cancelled + "/cancel", null, 200);
        UUID declined = id(authorize(merchantId, "15.51"));

        assertThat(awaitRecords(cancelled, 2)).extracting(NotificationRecord::getEventType)
                .containsExactlyInAnyOrder(PaymentEventType.PAYMENT_AUTHORIZED, PaymentEventType.PAYMENT_CANCELLED);
        assertThat(awaitRecords(declined, 1)).singleElement().satisfies(record -> {
            assertThat(record.getEventType()).isEqualTo(PaymentEventType.PAYMENT_DECLINED);
            assertThat(record.getMessage()).contains("INSUFFICIENT_FUNDS");
        });
    }

    @Test
    void rejectedRequestsPublishNoEvents() throws Exception {
        UUID merchantId = registerMerchant();
        postJson("/api/payments", paymentRequest(merchantId, "5000.00", "AZN"), 422);
        UUID paymentId = id(authorize(merchantId, "10.00"));

        awaitRecords(paymentId, 1);

        assertThat(notificationRecordRepository.findAll())
                .filteredOn(record -> record.getMerchantId().equals(merchantId))
                .hasSize(1);
    }

    private List<NotificationRecord> awaitRecords(UUID paymentId, int expectedCount) {
        await().atMost(TIMEOUT).pollInterval(Duration.ofMillis(250)).untilAsserted(() -> assertThat(
                notificationRecordRepository.findByPaymentIdOrderByEventTimestampAscRecordedAtAsc(paymentId))
                .hasSize(expectedCount));
        return notificationRecordRepository.findByPaymentIdOrderByEventTimestampAscRecordedAtAsc(paymentId);
    }
}
