package com.paymentlab.payment.domain;

import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

public final class PaymentSpecifications {

    private PaymentSpecifications() {
    }

    public static Specification<Payment> matching(UUID merchantId, PaymentStatus status) {
        return belongsToMerchant(merchantId).and(hasStatus(status));
    }

    private static Specification<Payment> belongsToMerchant(UUID merchantId) {
        return (root, query, builder) -> merchantId == null
                ? builder.conjunction()
                : builder.equal(root.get("merchantId"), merchantId);
    }

    private static Specification<Payment> hasStatus(PaymentStatus status) {
        return (root, query, builder) -> status == null
                ? builder.conjunction()
                : builder.equal(root.get("status"), status);
    }
}
