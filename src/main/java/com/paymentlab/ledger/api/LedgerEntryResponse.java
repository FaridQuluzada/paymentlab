package com.paymentlab.ledger.api;

import com.paymentlab.ledger.domain.EntryDirection;
import com.paymentlab.ledger.domain.LedgerAccount;
import com.paymentlab.ledger.domain.LedgerEntry;
import com.paymentlab.ledger.domain.LedgerReferenceType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record LedgerEntryResponse(
        UUID id,
        UUID operationId,
        UUID paymentId,
        UUID merchantId,
        LedgerReferenceType referenceType,
        UUID referenceId,
        LedgerAccount account,
        EntryDirection direction,
        BigDecimal amount,
        String currency,
        Instant createdAt) {

    public static LedgerEntryResponse from(LedgerEntry entry) {
        return new LedgerEntryResponse(
                entry.getId(),
                entry.getOperationId(),
                entry.getPaymentId(),
                entry.getMerchantId(),
                entry.getReferenceType(),
                entry.getReferenceId(),
                entry.getAccount(),
                entry.getDirection(),
                entry.getAmount(),
                entry.getCurrency(),
                entry.getCreatedAt());
    }
}
