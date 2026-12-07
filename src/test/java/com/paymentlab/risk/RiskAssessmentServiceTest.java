package com.paymentlab.risk;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.paymentlab.common.error.ErrorCode;
import com.paymentlab.configuration.PaymentLabProperties;
import com.paymentlab.merchant.domain.Merchant;
import com.paymentlab.merchant.domain.MerchantLimits;
import com.paymentlab.merchant.domain.MerchantRules;
import com.paymentlab.merchant.domain.MerchantStatus;
import com.paymentlab.risk.application.RiskAssessmentService;
import com.paymentlab.risk.application.RiskRejectedException;
import com.paymentlab.risk.domain.RiskContext;
import com.paymentlab.risk.domain.RiskDecision;
import com.paymentlab.risk.domain.RiskViolation;
import com.paymentlab.risk.domain.RiskViolationCode;
import com.paymentlab.risk.rule.DailyLimitRule;
import com.paymentlab.risk.rule.HighValueTransactionRule;
import com.paymentlab.risk.rule.InactiveMerchantRule;
import com.paymentlab.risk.rule.TransactionLimitRule;
import com.paymentlab.risk.rule.UnsupportedCurrencyRule;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RiskAssessmentServiceTest {

    private static final Instant NOW = Instant.parse("2025-06-01T15:30:00Z");

    private final AtomicReference<BigDecimal> usedToday = new AtomicReference<>(BigDecimal.ZERO);
    private final AtomicReference<Instant> requestedFrom = new AtomicReference<>();
    private RiskAssessmentService service;

    @BeforeEach
    void setUp() {
        PaymentLabProperties properties = new PaymentLabProperties(
                new PaymentLabProperties.Risk(new BigDecimal("10000.00")),
                new PaymentLabProperties.Provider(Map.of()),
                new PaymentLabProperties.Events("test-topic", 1));
        service = new RiskAssessmentService(List.of(
                new InactiveMerchantRule(),
                new UnsupportedCurrencyRule(),
                new TransactionLimitRule(),
                new DailyLimitRule((merchantId, currency, from) -> {
                    requestedFrom.set(from);
                    return usedToday.get();
                }, Clock.fixed(NOW, ZoneOffset.UTC)),
                new HighValueTransactionRule(properties)));
    }

    @Test
    void approvesPaymentWithinAllLimits() {
        RiskDecision decision = service.assess(context(merchant("5000.00", "20000.00", false), "4999.99", "AZN"));

        assertThat(decision.approved()).isTrue();
        assertThat(decision.violations()).isEmpty();
    }

    @Test
    void acceptsAmountEqualToPerTransactionLimit() {
        assertThat(service.assess(context(merchant("5000.00", "20000.00", false), "5000.00", "AZN")).approved())
                .isTrue();
    }

    @Test
    void rejectsAmountAbovePerTransactionLimit() {
        RiskDecision decision = service.assess(context(merchant("5000.00", "20000.00", false), "5000.01", "AZN"));

        assertThat(codes(decision)).containsExactly(RiskViolationCode.TRANSACTION_LIMIT_EXCEEDED);
    }

    @Test
    void rejectsPaymentThatWouldExceedDailyLimit() {
        usedToday.set(new BigDecimal("19500.00"));

        RiskDecision decision = service.assess(context(merchant("5000.00", "20000.00", false), "500.01", "AZN"));

        assertThat(codes(decision)).containsExactly(RiskViolationCode.DAILY_LIMIT_EXCEEDED);
        assertThat(decision.violations().getFirst().message()).contains("500.00 AZN");
        assertThat(requestedFrom.get()).isEqualTo(Instant.parse("2025-06-01T00:00:00Z"));
    }

    @Test
    void acceptsPaymentThatExactlyReachesDailyLimit() {
        usedToday.set(new BigDecimal("19500.00"));

        assertThat(service.assess(context(merchant("5000.00", "20000.00", false), "500.00", "AZN")).approved())
                .isTrue();
    }

    @Test
    void rejectsUnsupportedCurrency() {
        RiskDecision decision = service.assess(context(merchant("5000.00", "20000.00", false), "10.00", "EUR"));

        assertThat(codes(decision)).containsExactly(RiskViolationCode.UNSUPPORTED_CURRENCY);
    }

    @Test
    void rejectsInactiveMerchant() {
        Merchant merchant = merchant("5000.00", "20000.00", false);
        merchant.changeStatus(MerchantStatus.INACTIVE, NOW);

        assertThat(codes(service.assess(context(merchant, "10.00", "AZN"))))
                .containsExactly(RiskViolationCode.MERCHANT_INACTIVE);
    }

    @Test
    void rejectsHighValuePaymentUnlessMerchantIsEnabledForIt() {
        RiskDecision restricted = service.assess(
                context(merchant("25000.00", "100000.00", false), "10000.00", "AZN"));
        RiskDecision enabled = service.assess(context(merchant("25000.00", "100000.00", true), "10000.00", "AZN"));

        assertThat(codes(restricted)).containsExactly(RiskViolationCode.HIGH_VALUE_TRANSACTION);
        assertThat(enabled.approved()).isTrue();
    }

    @Test
    void reportsEveryViolationAndThrowsStructuredError() {
        Merchant merchant = merchant("100.00", "200.00", false);
        merchant.changeStatus(MerchantStatus.INACTIVE, NOW);
        RiskContext context = context(merchant, "150.00", "EUR");

        assertThat(codes(service.assess(context))).containsExactly(
                RiskViolationCode.MERCHANT_INACTIVE,
                RiskViolationCode.UNSUPPORTED_CURRENCY,
                RiskViolationCode.TRANSACTION_LIMIT_EXCEEDED);
        assertThatThrownBy(() -> service.assertAcceptable(context))
                .isInstanceOfSatisfying(RiskRejectedException.class, ex -> {
                    assertThat(ex.getCode()).isEqualTo(ErrorCode.RISK_REJECTED);
                    assertThat(ex.getDetails()).hasSize(3);
                });
    }

    private static List<RiskViolationCode> codes(RiskDecision decision) {
        return decision.violations().stream().map(RiskViolation::code).toList();
    }

    private static RiskContext context(Merchant merchant, String amount, String currency) {
        return new RiskContext(merchant, new BigDecimal(amount), currency);
    }

    private static Merchant merchant(String perTransactionLimit, String dailyLimit, boolean highValueAllowed) {
        return Merchant.register("Risk Test Merchant", Set.of("AZN", "USD"),
                new MerchantLimits(new BigDecimal(perTransactionLimit), new BigDecimal(dailyLimit), BigDecimal.ZERO),
                new MerchantRules(false, true, highValueAllowed), NOW);
    }
}
