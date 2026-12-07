package com.paymentlab.payment.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class PaymentStatusTest {

    @Test
    void authorizedCanOnlyBeCapturedOrCancelled() {
        assertThat(PaymentStatus.AUTHORIZED.allowedTransitions())
                .containsExactlyInAnyOrder(PaymentStatus.CAPTURED, PaymentStatus.CANCELLED);
    }

    @ParameterizedTest
    @EnumSource(value = PaymentStatus.class, names = {"CAPTURED", "PARTIALLY_REFUNDED"})
    void refundableStatusesMoveOnlyToRefundStates(PaymentStatus status) {
        assertThat(status.isRefundable()).isTrue();
        assertThat(status.allowedTransitions())
                .containsExactlyInAnyOrder(PaymentStatus.PARTIALLY_REFUNDED, PaymentStatus.REFUNDED);
    }

    @ParameterizedTest
    @EnumSource(value = PaymentStatus.class, names = {"REFUNDED", "CANCELLED", "DECLINED"})
    void terminalStatusesAllowNoTransitions(PaymentStatus status) {
        assertThat(status.allowedTransitions()).isEmpty();
        assertThat(status.isRefundable()).isFalse();
    }

    @Test
    void cancelledAndDeclinedPaymentsDoNotCountTowardsDailyVolume() {
        assertThat(PaymentStatus.countedTowardsDailyVolume())
                .doesNotContain(PaymentStatus.CANCELLED, PaymentStatus.DECLINED)
                .contains(PaymentStatus.AUTHORIZED, PaymentStatus.CAPTURED);
    }
}
