package com.paymentlab.payment.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.paymentlab.common.error.BusinessRuleViolationException;
import com.paymentlab.common.error.ErrorCode;
import com.paymentlab.common.error.InvalidStateTransitionException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PaymentTest {

    private static final Instant NOW = Instant.parse("2025-06-01T10:00:00Z");
    private static final Instant LATER = NOW.plusSeconds(60);

    @Test
    void authorizedPaymentStartsWithNothingRefunded() {
        Payment payment = authorized("100.00");

        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.AUTHORIZED);
        assertThat(payment.getRefundedAmount()).isEqualByComparingTo("0");
        assertThat(payment.refundableAmount()).isEqualByComparingTo("0");
        assertThat(payment.getProviderReference()).isEqualTo("SIM-1");
        assertThat(payment.getCreatedAt()).isEqualTo(NOW);
    }

    @Test
    void rejectsNonPositiveAmount() {
        assertThatThrownBy(() -> authorized("0.00")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void captureMovesAuthorizedPaymentToCaptured() {
        Payment payment = authorized("100.00");

        payment.capture(LATER);

        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.CAPTURED);
        assertThat(payment.getCapturedAt()).isEqualTo(LATER);
        assertThat(payment.getUpdatedAt()).isEqualTo(LATER);
        assertThat(payment.refundableAmount()).isEqualByComparingTo("100.00");
    }

    @Test
    void captureIsRejectedUnlessAuthorized() {
        Payment captured = authorized("100.00");
        captured.capture(LATER);
        Payment cancelled = authorized("100.00");
        cancelled.cancel(LATER);
        Payment declined = Payment.declined(UUID.randomUUID(), new BigDecimal("100.51"), "AZN", null,
                "INSUFFICIENT_FUNDS", NOW);

        assertThatThrownBy(() -> captured.capture(LATER)).isInstanceOf(InvalidStateTransitionException.class);
        assertThatThrownBy(() -> cancelled.capture(LATER)).isInstanceOf(InvalidStateTransitionException.class);
        assertThatThrownBy(() -> declined.capture(LATER)).isInstanceOf(InvalidStateTransitionException.class);
    }

    @Test
    void cancelIsAllowedOnlyBeforeCapture() {
        Payment payment = authorized("100.00");
        payment.cancel(LATER);
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.CANCELLED);
        assertThat(payment.getCancelledAt()).isEqualTo(LATER);

        Payment captured = authorized("100.00");
        captured.capture(LATER);
        assertThatThrownBy(() -> captured.cancel(LATER))
                .isInstanceOf(InvalidStateTransitionException.class)
                .hasMessageContaining("CAPTURED");
    }

    @Test
    void partialRefundsAccumulateUntilFullyRefunded() {
        Payment payment = authorized("100.00");
        payment.capture(LATER);

        payment.registerRefund(new BigDecimal("30.00"), LATER);
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.PARTIALLY_REFUNDED);
        assertThat(payment.refundableAmount()).isEqualByComparingTo("70.00");

        payment.registerRefund(new BigDecimal("70.00"), LATER);
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.REFUNDED);
        assertThat(payment.getRefundedAmount()).isEqualByComparingTo("100.00");
        assertThat(payment.refundableAmount()).isEqualByComparingTo("0");
    }

    @Test
    void refundCannotExceedRemainingAmount() {
        Payment payment = authorized("100.00");
        payment.capture(LATER);
        payment.registerRefund(new BigDecimal("80.00"), LATER);

        assertThatThrownBy(() -> payment.registerRefund(new BigDecimal("20.01"), LATER))
                .isInstanceOfSatisfying(BusinessRuleViolationException.class,
                        ex -> assertThat(ex.getCode()).isEqualTo(ErrorCode.REFUND_AMOUNT_EXCEEDED));
        assertThat(payment.getRefundedAmount()).isEqualByComparingTo("80.00");
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.PARTIALLY_REFUNDED);
    }

    @Test
    void refundRequiresCapturedPayment() {
        Payment authorized = authorized("100.00");
        Payment refunded = authorized("100.00");
        refunded.capture(LATER);
        refunded.registerRefund(new BigDecimal("100.00"), LATER);

        assertThatThrownBy(() -> authorized.registerRefund(new BigDecimal("10.00"), LATER))
                .isInstanceOf(InvalidStateTransitionException.class);
        assertThatThrownBy(() -> refunded.registerRefund(new BigDecimal("10.00"), LATER))
                .isInstanceOf(InvalidStateTransitionException.class);
    }

    private static Payment authorized(String amount) {
        return Payment.authorized(UUID.randomUUID(), new BigDecimal(amount), "AZN", "Order 1", "SIM-1", NOW);
    }
}
