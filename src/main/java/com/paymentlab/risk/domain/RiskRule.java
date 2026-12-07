package com.paymentlab.risk.domain;

import java.util.Optional;

public interface RiskRule {

    Optional<RiskViolation> evaluate(RiskContext context);
}
