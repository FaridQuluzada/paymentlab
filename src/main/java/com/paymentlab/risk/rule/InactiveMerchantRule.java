package com.paymentlab.risk.rule;

import com.paymentlab.risk.domain.RiskContext;
import com.paymentlab.risk.domain.RiskRule;
import com.paymentlab.risk.domain.RiskViolation;
import com.paymentlab.risk.domain.RiskViolationCode;
import java.util.Optional;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(10)
public class InactiveMerchantRule implements RiskRule {

    @Override
    public Optional<RiskViolation> evaluate(RiskContext context) {
        if (context.merchant().isActive()) {
            return Optional.empty();
        }
        return Optional.of(new RiskViolation(RiskViolationCode.MERCHANT_INACTIVE,
                "Merchant is not active and cannot accept payments"));
    }
}
