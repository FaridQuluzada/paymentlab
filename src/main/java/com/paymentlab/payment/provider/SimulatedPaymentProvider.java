package com.paymentlab.payment.provider;

import com.paymentlab.configuration.PaymentLabProperties;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class SimulatedPaymentProvider {

    private final Map<String, String> declineCodesByMinorUnits;

    public SimulatedPaymentProvider(PaymentLabProperties properties) {
        this.declineCodesByMinorUnits = properties.provider().declineCodesByMinorUnits();
    }

    public ProviderAuthorizationResult authorize(BigDecimal amount) {
        String declineCode = declineCodesByMinorUnits.get(minorUnits(amount));
        if (declineCode != null) {
            return ProviderAuthorizationResult.declined(declineCode);
        }
        return ProviderAuthorizationResult.approved("SIM-" + UUID.randomUUID());
    }

    private static String minorUnits(BigDecimal amount) {
        int minorUnits = amount.remainder(BigDecimal.ONE)
                .movePointRight(2)
                .setScale(0, RoundingMode.DOWN)
                .intValueExact();
        return String.format("%02d", minorUnits);
    }
}
