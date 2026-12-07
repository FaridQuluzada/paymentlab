package com.paymentlab.notification.event;

import java.time.Clock;
import java.util.Map;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Component
public class PaymentEventPublisher {

    private final ApplicationEventPublisher applicationEventPublisher;
    private final Clock clock;

    public PaymentEventPublisher(ApplicationEventPublisher applicationEventPublisher, Clock clock) {
        this.applicationEventPublisher = applicationEventPublisher;
        this.clock = clock;
    }

    public PaymentEvent publish(PaymentEventType eventType, UUID paymentId, UUID merchantId,
            Map<String, String> attributes) {
        PaymentEvent event = new PaymentEvent(UUID.randomUUID(), eventType, clock.instant(), paymentId, merchantId,
                attributes);
        applicationEventPublisher.publishEvent(event);
        return event;
    }
}
