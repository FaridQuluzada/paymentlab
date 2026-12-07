package com.paymentlab.payment.domain;

import com.paymentlab.common.error.BusinessRuleViolationException;
import com.paymentlab.common.error.ErrorCode;
import com.paymentlab.common.error.InvalidStateTransitionException;
import com.paymentlab.common.money.MonetaryAmounts;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "payments")
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "merchant_id", nullable = false, updatable = false)
    private UUID merchantId;

    @Column(nullable = false, updatable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, updatable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private PaymentStatus status;

    @Column(updatable = false, length = 255)
    private String description;

    @Column(name = "refunded_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal refundedAmount;

    @Column(name = "decline_code", updatable = false, length = 64)
    private String declineCode;

    @Column(name = "provider_reference", updatable = false, length = 64)
    private String providerReference;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "captured_at")
    private Instant capturedAt;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    @Version
    @Column(nullable = false)
    private long version;

    protected Payment() {
    }

    private Payment(UUID merchantId, BigDecimal amount, String currency, String description, PaymentStatus status,
            String providerReference, String declineCode, Instant now) {
        if (amount.signum() <= 0) {
            throw new IllegalArgumentException("Payment amount must be positive");
        }
        this.merchantId = merchantId;
        this.amount = MonetaryAmounts.normalize(amount);
        this.currency = currency;
        this.description = description;
        this.status = status;
        this.providerReference = providerReference;
        this.declineCode = declineCode;
        this.refundedAmount = MonetaryAmounts.zero();
        this.createdAt = now;
        this.updatedAt = now;
    }

    public static Payment authorized(UUID merchantId, BigDecimal amount, String currency, String description,
            String providerReference, Instant now) {
        return new Payment(merchantId, amount, currency, description, PaymentStatus.AUTHORIZED, providerReference,
                null, now);
    }

    public static Payment declined(UUID merchantId, BigDecimal amount, String currency, String description,
            String declineCode, Instant now) {
        return new Payment(merchantId, amount, currency, description, PaymentStatus.DECLINED, null, declineCode,
                now);
    }

    public void capture(Instant now) {
        transitionTo(PaymentStatus.CAPTURED, "captured", now);
        this.capturedAt = now;
    }

    public void cancel(Instant now) {
        transitionTo(PaymentStatus.CANCELLED, "cancelled", now);
        this.cancelledAt = now;
    }

    public void ensureRefundable() {
        if (!status.isRefundable()) {
            throw new InvalidStateTransitionException(
                    "Payment in status " + status + " cannot be refunded; only captured payments are refundable");
        }
    }

    public void registerRefund(BigDecimal refundAmount, Instant now) {
        ensureRefundable();
        if (refundAmount.signum() <= 0) {
            throw new IllegalArgumentException("Refund amount must be positive");
        }
        BigDecimal refundable = refundableAmount();
        if (MonetaryAmounts.isGreaterThan(refundAmount, refundable)) {
            throw new BusinessRuleViolationException(ErrorCode.REFUND_AMOUNT_EXCEEDED,
                    "Refund amount " + refundAmount.toPlainString() + " exceeds the remaining refundable amount of "
                            + refundable.toPlainString() + " " + currency);
        }
        this.refundedAmount = refundedAmount.add(refundAmount);
        PaymentStatus target = MonetaryAmounts.isEqual(refundedAmount, amount)
                ? PaymentStatus.REFUNDED
                : PaymentStatus.PARTIALLY_REFUNDED;
        transitionTo(target, "refunded", now);
    }

    public BigDecimal refundableAmount() {
        return status.isRefundable() ? amount.subtract(refundedAmount) : MonetaryAmounts.zero();
    }

    private void transitionTo(PaymentStatus target, String action, Instant now) {
        if (!status.canTransitionTo(target)) {
            throw new InvalidStateTransitionException(
                    "Payment in status " + status + " cannot be " + action);
        }
        this.status = target;
        this.updatedAt = now;
    }

    public UUID getId() {
        return id;
    }

    public UUID getMerchantId() {
        return merchantId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public String getDescription() {
        return description;
    }

    public BigDecimal getRefundedAmount() {
        return refundedAmount;
    }

    public String getDeclineCode() {
        return declineCode;
    }

    public String getProviderReference() {
        return providerReference;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Instant getCapturedAt() {
        return capturedAt;
    }

    public Instant getCancelledAt() {
        return cancelledAt;
    }
}
