package com.paymentlab.notification.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.paymentlab.configuration.PaymentLabProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class KafkaPaymentEventRelay {

    private static final Logger log = LoggerFactory.getLogger(KafkaPaymentEventRelay.class);

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final String topic;

    public KafkaPaymentEventRelay(KafkaTemplate<String, String> kafkaTemplate, ObjectMapper objectMapper,
            PaymentLabProperties properties) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.topic = properties.events().topic();
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void relay(PaymentEvent event) {
        try {
            String payload = objectMapper.writeValueAsString(event);
            kafkaTemplate.send(topic, event.aggregateId().toString(), payload)
                    .whenComplete((result, failure) -> logOutcome(event, failure));
        } catch (JsonProcessingException | RuntimeException ex) {
            logOutcome(event, ex);
        }
    }

    private void logOutcome(PaymentEvent event, Throwable failure) {
        if (failure == null) {
            log.info("Payment event published: eventId={} type={} paymentId={}", event.eventId(), event.eventType(),
                    event.aggregateId());
        } else {
            log.error("Payment event could not be published: eventId={} type={} paymentId={}", event.eventId(),
                    event.eventType(), event.aggregateId(), failure);
        }
    }
}
