package com.paymentlab.payment.domain;

import java.util.EnumSet;
import java.util.Set;

public enum PaymentStatus {
    AUTHORIZED,
    CAPTURED,
    PARTIALLY_REFUNDED,
    REFUNDED,
    CANCELLED,
    DECLINED;

    public Set<PaymentStatus> allowedTransitions() {
        return switch (this) {
            case AUTHORIZED -> EnumSet.of(CAPTURED, CANCELLED);
            case CAPTURED, PARTIALLY_REFUNDED -> EnumSet.of(PARTIALLY_REFUNDED, REFUNDED);
            case REFUNDED, CANCELLED, DECLINED -> EnumSet.noneOf(PaymentStatus.class);
        };
    }

    public boolean canTransitionTo(PaymentStatus target) {
        return allowedTransitions().contains(target);
    }

    public boolean isRefundable() {
        return this == CAPTURED || this == PARTIALLY_REFUNDED;
    }

    public static Set<PaymentStatus> countedTowardsDailyVolume() {
        return EnumSet.of(AUTHORIZED, CAPTURED, PARTIALLY_REFUNDED, REFUNDED);
    }
}
