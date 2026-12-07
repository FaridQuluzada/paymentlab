package com.paymentlab.ledger.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record LedgerPosting(
        UUID operationId,
        UUID paymentId,
        UUID merchantId,
        LedgerReferenceType referenceType,
        UUID referenceId,
        String currency,
        List<Line> lines) {

    public record Line(LedgerAccount account, EntryDirection direction, BigDecimal amount) {

        public Line {
            if (amount == null || amount.signum() <= 0) {
                throw new IllegalArgumentException("Ledger line amount must be positive");
            }
        }
    }

    public LedgerPosting {
        lines = List.copyOf(lines);
        if (lines.size() < 2) {
            throw new IllegalArgumentException("A ledger posting needs at least one debit and one credit line");
        }
        BigDecimal debits = total(lines, EntryDirection.DEBIT);
        BigDecimal credits = total(lines, EntryDirection.CREDIT);
        if (debits.compareTo(credits) != 0) {
            throw new IllegalArgumentException(
                    "Ledger posting is not balanced: debits=" + debits + " credits=" + credits);
        }
    }

    public static LedgerPosting forCapture(UUID paymentId, UUID merchantId, BigDecimal amount, String currency) {
        return new LedgerPosting(UUID.randomUUID(), paymentId, merchantId, LedgerReferenceType.PAYMENT_CAPTURE,
                paymentId, currency, List.of(
                        new Line(LedgerAccount.CUSTOMER_FUNDS_CLEARING, EntryDirection.DEBIT, amount),
                        new Line(LedgerAccount.MERCHANT_PAYABLE, EntryDirection.CREDIT, amount)));
    }

    public static LedgerPosting forRefund(UUID paymentId, UUID refundId, UUID merchantId, BigDecimal amount,
            String currency) {
        return new LedgerPosting(UUID.randomUUID(), paymentId, merchantId, LedgerReferenceType.REFUND, refundId,
                currency, List.of(
                        new Line(LedgerAccount.MERCHANT_PAYABLE, EntryDirection.DEBIT, amount),
                        new Line(LedgerAccount.CUSTOMER_FUNDS_CLEARING, EntryDirection.CREDIT, amount)));
    }

    public List<LedgerEntry> toEntries(Instant createdAt) {
        return lines.stream()
                .map(line -> new LedgerEntry(this, line, createdAt))
                .toList();
    }

    private static BigDecimal total(List<Line> lines, EntryDirection direction) {
        return lines.stream()
                .filter(line -> line.direction() == direction)
                .map(Line::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
