package com.paymentlab.risk.rule;

import com.paymentlab.configuration.PaymentLabProperties;
import com.paymentlab.risk.domain.RiskContext;
import com.paymentlab.risk.domain.RiskRule;
import com.paymentlab.risk.domain.RiskViolation;
import com.paymentlab.risk.domain.RiskViolationCode;
import java.math.BigDecimal;
import java.util.Optional;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(50)
public class HighValueTransactionRule implements RiskRule {

    private final BigDecimal highValueThreshold;

    public HighValueTransactionRule(PaymentLabProperties properties) {
        this.highValueThreshold = properties.risk().highValueThreshold();
    }

    @Override
    public Optional<RiskViolation> evaluate(RiskContext context) {
        boolean highValue = context.amount().compareTo(highValueThreshold) >= 0;
        if (!highValue || context.merchant().getRules().highValueAllowed()) {
            return Optional.empty();
        }
        return Optional.of(new RiskViolation(RiskViolationCode.HIGH_VALUE_TRANSACTION,
                "Amount reaches the high-value threshold of " + highValueThreshold.toPlainString()
                        + " and the merchant is not enabled for high-value transactions"));
    }
}
