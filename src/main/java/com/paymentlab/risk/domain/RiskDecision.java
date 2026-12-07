package com.paymentlab.risk.domain;

import java.util.List;

public record RiskDecision(List<RiskViolation> violations) {

    public RiskDecision {
        violations = List.copyOf(violations);
    }

    public boolean approved() {
        return violations.isEmpty();
    }
}
