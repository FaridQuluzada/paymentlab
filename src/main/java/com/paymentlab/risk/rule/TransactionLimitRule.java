package com.paymentlab.risk.rule;

import com.paymentlab.common.money.MonetaryAmounts;
import com.paymentlab.risk.domain.RiskContext;
import com.paymentlab.risk.domain.RiskRule;
import com.paymentlab.risk.domain.RiskViolation;
import com.paymentlab.risk.domain.RiskViolationCode;
import java.math.BigDecimal;
import java.util.Optional;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(30)
public class TransactionLimitRule implements RiskRule {

    @Override
    public Optional<RiskViolation> evaluate(RiskContext context) {
        BigDecimal limit = context.merchant().getLimits().perTransactionLimit();
        if (!MonetaryAmounts.isGreaterThan(context.amount(), limit)) {
            return Optional.empty();
        }
        return Optional.of(new RiskViolation(RiskViolationCode.TRANSACTION_LIMIT_EXCEEDED,
                "Amount exceeds the merchant's per-transaction limit of " + limit.toPlainString()));
    }
}
