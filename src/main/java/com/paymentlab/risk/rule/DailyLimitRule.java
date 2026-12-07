package com.paymentlab.risk.rule;

import com.paymentlab.common.money.MonetaryAmounts;
import com.paymentlab.risk.domain.DailyVolumeProvider;
import com.paymentlab.risk.domain.RiskContext;
import com.paymentlab.risk.domain.RiskRule;
import com.paymentlab.risk.domain.RiskViolation;
import com.paymentlab.risk.domain.RiskViolationCode;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(40)
public class DailyLimitRule implements RiskRule {

    private final DailyVolumeProvider dailyVolumeProvider;
    private final Clock clock;

    public DailyLimitRule(DailyVolumeProvider dailyVolumeProvider, Clock clock) {
        this.dailyVolumeProvider = dailyVolumeProvider;
        this.clock = clock;
    }

    @Override
    public Optional<RiskViolation> evaluate(RiskContext context) {
        Instant startOfDay = LocalDate.now(clock.withZone(ZoneOffset.UTC)).atStartOfDay(ZoneOffset.UTC).toInstant();
        BigDecimal usedToday = dailyVolumeProvider.volumeSince(context.merchant().getId(), context.currency(),
                startOfDay);
        BigDecimal limit = context.merchant().getLimits().dailyLimit();
        if (!MonetaryAmounts.isGreaterThan(usedToday.add(context.amount()), limit)) {
            return Optional.empty();
        }
        BigDecimal remaining = limit.subtract(usedToday).max(BigDecimal.ZERO);
        return Optional.of(new RiskViolation(RiskViolationCode.DAILY_LIMIT_EXCEEDED,
                "Amount exceeds the merchant's remaining daily limit of " + remaining.toPlainString() + " "
                        + context.currency()));
    }
}
