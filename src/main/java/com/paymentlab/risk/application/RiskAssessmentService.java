package com.paymentlab.risk.application;

import com.paymentlab.risk.domain.RiskContext;
import com.paymentlab.risk.domain.RiskDecision;
import com.paymentlab.risk.domain.RiskRule;
import com.paymentlab.risk.domain.RiskViolation;
import com.paymentlab.risk.domain.RiskViolationCode;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class RiskAssessmentService {

    private static final Logger log = LoggerFactory.getLogger(RiskAssessmentService.class);

    private final List<RiskRule> rules;

    public RiskAssessmentService(List<RiskRule> rules) {
        this.rules = List.copyOf(rules);
    }

    public RiskDecision assess(RiskContext context) {
        List<RiskViolation> violations = rules.stream()
                .map(rule -> rule.evaluate(context))
                .flatMap(Optional::stream)
                .toList();
        return new RiskDecision(violations);
    }

    public void assertAcceptable(RiskContext context) {
        RiskDecision decision = assess(context);
        if (!decision.approved()) {
            List<RiskViolationCode> codes = decision.violations().stream().map(RiskViolation::code).toList();
            log.warn("Risk validation rejected payment: merchantId={} currency={} violations={}",
                    context.merchant().getId(), context.currency(), codes);
            throw new RiskRejectedException(decision);
        }
    }
}
