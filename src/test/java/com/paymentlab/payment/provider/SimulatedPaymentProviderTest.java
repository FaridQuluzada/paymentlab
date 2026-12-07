package com.paymentlab.payment.provider;

import static org.assertj.core.api.Assertions.assertThat;

import com.paymentlab.configuration.PaymentLabProperties;
import java.math.BigDecimal;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SimulatedPaymentProviderTest {

    private final SimulatedPaymentProvider provider = new SimulatedPaymentProvider(new PaymentLabProperties(
            new PaymentLabProperties.Risk(new BigDecimal("10000.00")),
            new PaymentLabProperties.Provider(Map.of("51", "INSUFFICIENT_FUNDS", "05", "DO_NOT_HONOR")),
            new PaymentLabProperties.Events("test-topic", 1)));

    @Test
    void approvesAmountsWithoutConfiguredDeclineSuffix() {
        ProviderAuthorizationResult result = provider.authorize(new BigDecimal("100.00"));

        assertThat(result.approved()).isTrue();
        assertThat(result.providerReference()).startsWith("SIM-");
        assertThat(result.declineCode()).isNull();
    }

    @Test
    void declinesAmountsWhoseMinorUnitsAreConfigured() {
        ProviderAuthorizationResult result = provider.authorize(new BigDecimal("20.51"));

        assertThat(result.approved()).isFalse();
        assertThat(result.declineCode()).isEqualTo("INSUFFICIENT_FUNDS");
        assertThat(result.providerReference()).isNull();
    }

    @Test
    void matchesSingleDigitMinorUnitsWithLeadingZero() {
        assertThat(provider.authorize(new BigDecimal("7.05")).declineCode()).isEqualTo("DO_NOT_HONOR");
        assertThat(provider.authorize(new BigDecimal("7.50")).approved()).isTrue();
    }
}
