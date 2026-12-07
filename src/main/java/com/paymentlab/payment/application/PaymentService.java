package com.paymentlab.payment.application;

import com.paymentlab.common.error.ResourceNotFoundException;
import com.paymentlab.common.money.MonetaryAmounts;
import com.paymentlab.ledger.application.LedgerService;
import com.paymentlab.merchant.application.MerchantPaymentPolicy;
import com.paymentlab.merchant.application.MerchantService;
import com.paymentlab.merchant.domain.Merchant;
import com.paymentlab.notification.event.PaymentEventPublisher;
import com.paymentlab.notification.event.PaymentEventType;
import com.paymentlab.payment.domain.Payment;
import com.paymentlab.payment.domain.PaymentRepository;
import com.paymentlab.payment.domain.PaymentSpecifications;
import com.paymentlab.payment.domain.PaymentStatus;
import com.paymentlab.payment.provider.ProviderAuthorizationResult;
import com.paymentlab.payment.provider.SimulatedPaymentProvider;
import com.paymentlab.risk.application.RiskAssessmentService;
import com.paymentlab.risk.domain.RiskContext;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);
    private static final Sort HISTORY_ORDER = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.asc("id"));

    private final PaymentRepository paymentRepository;
    private final MerchantService merchantService;
    private final MerchantPaymentPolicy merchantPaymentPolicy;
    private final RiskAssessmentService riskAssessmentService;
    private final SimulatedPaymentProvider paymentProvider;
    private final LedgerService ledgerService;
    private final PaymentEventPublisher eventPublisher;
    private final Clock clock;

    public PaymentService(PaymentRepository paymentRepository, MerchantService merchantService,
            MerchantPaymentPolicy merchantPaymentPolicy, RiskAssessmentService riskAssessmentService,
            SimulatedPaymentProvider paymentProvider, LedgerService ledgerService,
            PaymentEventPublisher eventPublisher, Clock clock) {
        this.paymentRepository = paymentRepository;
        this.merchantService = merchantService;
        this.merchantPaymentPolicy = merchantPaymentPolicy;
        this.riskAssessmentService = riskAssessmentService;
        this.paymentProvider = paymentProvider;
        this.ledgerService = ledgerService;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    @Transactional
    public Payment authorize(UUID merchantId, BigDecimal requestedAmount, String currency, String description) {
        Merchant merchant = merchantService.get(merchantId);
        BigDecimal amount = MonetaryAmounts.normalize(requestedAmount);

        riskAssessmentService.assertAcceptable(new RiskContext(merchant, amount, currency));
        merchantPaymentPolicy.validatePayment(merchant, amount, description);

        Instant now = clock.instant();
        ProviderAuthorizationResult result = paymentProvider.authorize(amount);
        Payment payment = result.approved()
                ? Payment.authorized(merchantId, amount, currency, description, result.providerReference(), now)
                : Payment.declined(merchantId, amount, currency, description, result.declineCode(), now);
        payment = paymentRepository.save(payment);

        if (result.approved()) {
            log.info("Payment authorized: paymentId={} merchantId={} amount={} currency={}", payment.getId(),
                    merchantId, amount, currency);
            publish(PaymentEventType.PAYMENT_AUTHORIZED, payment);
        } else {
            log.info("Payment declined by provider: paymentId={} merchantId={} declineCode={}", payment.getId(),
                    merchantId, result.declineCode());
            publish(PaymentEventType.PAYMENT_DECLINED, payment);
        }
        return payment;
    }

    @Transactional
    public Payment capture(UUID paymentId) {
        Payment payment = getForUpdate(paymentId);
        payment.capture(clock.instant());
        ledgerService.recordCapture(payment.getId(), payment.getMerchantId(), payment.getAmount(),
                payment.getCurrency());
        log.info("Payment captured: paymentId={} merchantId={} amount={} currency={}", payment.getId(),
                payment.getMerchantId(), payment.getAmount(), payment.getCurrency());
        publish(PaymentEventType.PAYMENT_CAPTURED, payment);
        return payment;
    }

    @Transactional
    public Payment cancel(UUID paymentId) {
        Payment payment = getForUpdate(paymentId);
        payment.cancel(clock.instant());
        log.info("Payment cancelled: paymentId={} merchantId={}", payment.getId(), payment.getMerchantId());
        publish(PaymentEventType.PAYMENT_CANCELLED, payment);
        return payment;
    }

    @Transactional(readOnly = true)
    public Payment get(UUID paymentId) {
        return paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment", paymentId));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public Payment getForUpdate(UUID paymentId) {
        return paymentRepository.findByIdForUpdate(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment", paymentId));
    }

    @Transactional(readOnly = true)
    public Page<Payment> search(UUID merchantId, PaymentStatus status, int page, int size) {
        return paymentRepository.findAll(PaymentSpecifications.matching(merchantId, status),
                PageRequest.of(page, size, HISTORY_ORDER));
    }

    private void publish(PaymentEventType eventType, Payment payment) {
        Map<String, String> attributes = new LinkedHashMap<>();
        attributes.put("amount", payment.getAmount().toPlainString());
        attributes.put("currency", payment.getCurrency());
        attributes.put("status", payment.getStatus().name());
        if (payment.getDeclineCode() != null) {
            attributes.put("declineCode", payment.getDeclineCode());
        }
        eventPublisher.publish(eventType, payment.getId(), payment.getMerchantId(), attributes);
    }
}
