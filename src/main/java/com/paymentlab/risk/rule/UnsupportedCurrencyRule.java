package com.paymentlab.risk.rule;

import com.paymentlab.risk.domain.RiskContext;
import com.paymentlab.risk.domain.RiskRule;
import com.paymentlab.risk.domain.RiskViolation;
import com.paymentlab.risk.domain.RiskViolationCode;
import java.util.Optional;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(20)
public class UnsupportedCurrencyRule implements RiskRule {

    @Override
    public Optional<RiskViolation> evaluate(RiskContext context) {
        if (context.merchant().supportsCurrency(context.currency())) {
            return Optional.empty();
        }
        return Optional.of(new RiskViolation(RiskViolationCode.UNSUPPORTED_CURRENCY,
                "Currency " + context.currency() + " is not supported by the merchant; supported currencies: "
                        + context.merchant().getSupportedCurrencies()));
    }
}
