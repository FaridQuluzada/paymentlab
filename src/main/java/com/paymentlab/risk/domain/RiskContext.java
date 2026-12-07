package com.paymentlab.risk.domain;

import com.paymentlab.merchant.domain.Merchant;
import java.math.BigDecimal;

public record RiskContext(Merchant merchant, BigDecimal amount, String currency) {
}
