package com.paymentlab.merchant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.paymentlab.common.error.ApiError;
import com.paymentlab.common.error.BusinessRuleViolationException;
import com.paymentlab.common.error.ErrorCode;
import com.paymentlab.merchant.application.MerchantPaymentPolicy;
import com.paymentlab.merchant.domain.Merchant;
import com.paymentlab.merchant.domain.MerchantLimits;
import com.paymentlab.merchant.domain.MerchantRules;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Set;
import org.junit.jupiter.api.Test;

class MerchantPaymentPolicyTest {

    private final MerchantPaymentPolicy policy = new MerchantPaymentPolicy();

    @Test
    void acceptsPaymentThatSatisfiesMerchantRules() {
        Merchant merchant = merchant("10.00", true, true);

        assertThatCode(() -> policy.validatePayment(merchant, new BigDecimal("10.00"), "Flight booking"))
                .doesNotThrowAnyException();
    }

    @Test
    void rejectsAmountBelowMerchantMinimumAndMissingDescription() {
        Merchant merchant = merchant("10.00", true, true);

        assertThatThrownBy(() -> policy.validatePayment(merchant, new BigDecimal("9.99"), "  "))
                .isInstanceOfSatisfying(BusinessRuleViolationException.class, ex -> {
                    assertThat(ex.getCode()).isEqualTo(ErrorCode.MERCHANT_RULE_VIOLATION);
                    assertThat(ex.getDetails()).extracting(ApiError.Detail::field)
                            .containsExactly("amount", "description");
                });
    }

    @Test
    void descriptionIsOptionalWhenMerchantDoesNotRequireIt() {
        Merchant merchant = merchant("0.00", false, true);

        assertThatCode(() -> policy.validatePayment(merchant, new BigDecimal("0.01"), null))
                .doesNotThrowAnyException();
    }

    @Test
    void partialRefundsFollowMerchantConfiguration() {
        assertThatCode(() -> policy.validatePartialRefund(merchant("0.00", false, true)))
                .doesNotThrowAnyException();
        assertThatThrownBy(() -> policy.validatePartialRefund(merchant("0.00", false, false)))
                .isInstanceOfSatisfying(BusinessRuleViolationException.class,
                        ex -> assertThat(ex.getCode()).isEqualTo(ErrorCode.PARTIAL_REFUND_NOT_ALLOWED));
    }

    @Test
    void merchantLimitsMustBeConsistent() {
        assertThatThrownBy(() -> new MerchantLimits(new BigDecimal("500.00"), new BigDecimal("100.00"),
                BigDecimal.ZERO)).isInstanceOf(IllegalArgumentException.class);
    }

    private static Merchant merchant(String minAmount, boolean descriptionRequired, boolean partialRefunds) {
        return Merchant.register("Policy Test Merchant", Set.of("AZN"),
                new MerchantLimits(new BigDecimal("1000.00"), new BigDecimal("5000.00"), new BigDecimal(minAmount)),
                new MerchantRules(descriptionRequired, partialRefunds, false),
                Instant.parse("2025-06-01T10:00:00Z"));
    }
}
