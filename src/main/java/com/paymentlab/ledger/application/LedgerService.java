package com.paymentlab.ledger.application;

import com.paymentlab.ledger.domain.LedgerEntry;
import com.paymentlab.ledger.domain.LedgerEntryRepository;
import com.paymentlab.ledger.domain.LedgerPosting;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LedgerService {

    private static final Logger log = LoggerFactory.getLogger(LedgerService.class);

    private final LedgerEntryRepository ledgerEntryRepository;
    private final Clock clock;

    public LedgerService(LedgerEntryRepository ledgerEntryRepository, Clock clock) {
        this.ledgerEntryRepository = ledgerEntryRepository;
        this.clock = clock;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public List<LedgerEntry> recordCapture(UUID paymentId, UUID merchantId, BigDecimal amount, String currency) {
        return post(LedgerPosting.forCapture(paymentId, merchantId, amount, currency));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public List<LedgerEntry> recordRefund(UUID paymentId, UUID refundId, UUID merchantId, BigDecimal amount,
            String currency) {
        return post(LedgerPosting.forRefund(paymentId, refundId, merchantId, amount, currency));
    }

    @Transactional(readOnly = true)
    public List<LedgerEntry> findByPayment(UUID paymentId) {
        return ledgerEntryRepository.findByPaymentIdOrderByCreatedAtAscDirectionDesc(paymentId);
    }

    private List<LedgerEntry> post(LedgerPosting posting) {
        List<LedgerEntry> entries = ledgerEntryRepository.saveAll(posting.toEntries(clock.instant()));
        log.info("Ledger posting recorded: operationId={} type={} paymentId={} referenceId={} entries={}",
                posting.operationId(), posting.referenceType(), posting.paymentId(), posting.referenceId(),
                entries.size());
        return entries;
    }
}
