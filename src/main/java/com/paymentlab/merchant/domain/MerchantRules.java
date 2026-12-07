package com.paymentlab.merchant.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public record MerchantRules(
        @Column(name = "description_required", nullable = false)
        boolean descriptionRequired,
        @Column(name = "partial_refunds_allowed", nullable = false)
        boolean partialRefundsAllowed,
        @Column(name = "high_value_allowed", nullable = false)
        boolean highValueAllowed) {
}
