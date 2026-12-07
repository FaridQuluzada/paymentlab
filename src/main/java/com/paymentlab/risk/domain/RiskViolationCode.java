package com.paymentlab.risk.domain;

public enum RiskViolationCode {
    MERCHANT_INACTIVE,
    UNSUPPORTED_CURRENCY,
    TRANSACTION_LIMIT_EXCEEDED,
    DAILY_LIMIT_EXCEEDED,
    HIGH_VALUE_TRANSACTION
}
