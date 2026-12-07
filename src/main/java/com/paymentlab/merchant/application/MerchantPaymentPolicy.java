package com.paymentlab.merchant.application;

import com.paymentlab.common.error.ApiError;
import com.paymentlab.common.error.BusinessRuleViolationException;
import com.paymentlab.common.error.ErrorCode;
import com.paymentlab.merchant.domain.Merchant;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class MerchantPaymentPolicy {

    public void validatePayment(Merchant merchant, BigDecimal amount, String description) {
        List<ApiError.Detail> violations = new ArrayList<>();
        BigDecimal minimum = merchant.getLimits().minTransactionAmount();
        if (amount.compareTo(minimum) < 0) {
            violations.add(ApiError.Detail.ofField("amount",
                    "must be at least " + minimum.toPlainString() + " for this merchant"));
        }
        if (merchant.getRules().descriptionRequired() && (description == null || description.isBlank())) {
            violations.add(ApiError.Detail.ofField("description", "is required for this merchant"));
        }
        if (!violations.isEmpty()) {
            throw new BusinessRuleViolationException(ErrorCode.MERCHANT_RULE_VIOLATION,
                    "Payment does not satisfy the merchant's payment rules", violations);
        }
    }

    public void validatePartialRefund(Merchant merchant) {
        if (!merchant.getRules().partialRefundsAllowed()) {
            throw new BusinessRuleViolationException(ErrorCode.PARTIAL_REFUND_NOT_ALLOWED,
                    "This merchant accepts full refunds only");
        }
    }
}
