package com.paymentlab.risk.application;

import com.paymentlab.common.error.ApiError;
import com.paymentlab.common.error.BusinessRuleViolationException;
import com.paymentlab.common.error.ErrorCode;
import com.paymentlab.risk.domain.RiskDecision;

public class RiskRejectedException extends BusinessRuleViolationException {

    public RiskRejectedException(RiskDecision decision) {
        super(ErrorCode.RISK_REJECTED, "Payment was rejected by risk validation",
                decision.violations().stream()
                        .map(violation -> ApiError.Detail.ofCode(violation.code().name(), violation.message()))
                        .toList());
    }
}
