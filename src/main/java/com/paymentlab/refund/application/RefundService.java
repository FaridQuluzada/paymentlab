package com.paymentlab.refund.application;

import com.paymentlab.common.money.MonetaryAmounts;
import com.paymentlab.ledger.application.LedgerService;
import com.paymentlab.merchant.application.MerchantPaymentPolicy;
import com.paymentlab.merchant.application.MerchantService;
import com.paymentlab.notification.event.PaymentEventPublisher;
import com.paymentlab.notification.event.PaymentEventType;
import com.paymentlab.payment.application.PaymentService;
import com.paymentlab.payment.domain.Payment;
import com.paymentlab.refund.domain.Refund;
import com.paymentlab.refund.domain.RefundRepository;
import com.paymentlab.refund.domain.RefundType;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RefundService {

    private static final Logger log = LoggerFactory.getLogger(RefundService.class);

    private final RefundRepository refundRepository;
    private final PaymentService paymentService;
    private final MerchantService merchantService;
    private final MerchantPaymentPolicy merchantPaymentPolicy;
    private final LedgerService ledgerService;
    private final PaymentEventPublisher eventPublisher;
    private final Clock clock;

    public RefundService(RefundRepository refundRepository, PaymentService paymentService,
            MerchantService merchantService, MerchantPaymentPolicy merchantPaymentPolicy,
            LedgerService ledgerService, PaymentEventPublisher eventPublisher, Clock clock) {
        this.refundRepository = refundRepository;
        this.paymentService = paymentService;
        this.merchantService = merchantService;
        this.merchantPaymentPolicy = merchantPaymentPolicy;
        this.ledgerService = ledgerService;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    @Transactional
    public Refund refund(UUID paymentId, BigDecimal requestedAmount, String reason) {
        Payment payment = paymentService.getForUpdate(paymentId);
        payment.ensureRefundable();

        BigDecimal amount = requestedAmount == null
                ? payment.refundableAmount()
                : MonetaryAmounts.normalize(requestedAmount);
        RefundType type = MonetaryAmounts.isEqual(amount, payment.getAmount()) ? RefundType.FULL : RefundType.PARTIAL;
        if (type == RefundType.PARTIAL) {
            merchantPaymentPolicy.validatePartialRefund(merchantService.get(payment.getMerchantId()));
        }

        Instant now = clock.instant();
        payment.registerRefund(amount, now);
        Refund refund = refundRepository.save(
                new Refund(payment.getId(), amount, payment.getCurrency(), type, reason, now));
        ledgerService.recordRefund(payment.getId(), refund.getId(), payment.getMerchantId(), amount,
                payment.getCurrency());

        log.info("Refund created: refundId={} paymentId={} type={} amount={} currency={} paymentStatus={}",
                refund.getId(), payment.getId(), type, amount, payment.getCurrency(), payment.getStatus());
        eventPublisher.publish(PaymentEventType.PAYMENT_REFUNDED, payment.getId(), payment.getMerchantId(), Map.of(
                "refundId", refund.getId().toString(),
                "refundAmount", amount.toPlainString(),
                "currency", payment.getCurrency(),
                "status", payment.getStatus().name()));
        return refund;
    }

    @Transactional(readOnly = true)
    public List<Refund> history(UUID paymentId) {
        Payment payment = paymentService.get(paymentId);
        return refundRepository.findByPaymentIdOrderByCreatedAtAsc(payment.getId());
    }
}
