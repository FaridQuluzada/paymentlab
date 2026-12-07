package com.paymentlab.ledger.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LedgerPostingTest {

    private static final Instant NOW = Instant.parse("2025-06-01T10:00:00Z");
    private static final UUID PAYMENT_ID = UUID.randomUUID();
    private static final UUID MERCHANT_ID = UUID.randomUUID();

    @Test
    void capturePostingDebitsClearingAndCreditsMerchant() {
        LedgerPosting posting = LedgerPosting.forCapture(PAYMENT_ID, MERCHANT_ID, new BigDecimal("250.00"), "AZN");

        List<LedgerEntry> entries = posting.toEntries(NOW);

        assertThat(entries).hasSize(2);
        assertThat(entries).allSatisfy(entry -> {
            assertThat(entry.getOperationId()).isEqualTo(posting.operationId());
            assertThat(entry.getPaymentId()).isEqualTo(PAYMENT_ID);
            assertThat(entry.getReferenceType()).isEqualTo(LedgerReferenceType.PAYMENT_CAPTURE);
            assertThat(entry.getReferenceId()).isEqualTo(PAYMENT_ID);
            assertThat(entry.getAmount()).isEqualByComparingTo("250.00");
            assertThat(entry.getCreatedAt()).isEqualTo(NOW);
        });
        assertThat(entries).extracting(LedgerEntry::getAccount, LedgerEntry::getDirection).containsExactly(
                tuple(LedgerAccount.CUSTOMER_FUNDS_CLEARING, EntryDirection.DEBIT),
                tuple(LedgerAccount.MERCHANT_PAYABLE, EntryDirection.CREDIT));
    }

    @Test
    void refundPostingCompensatesTheCapture() {
        UUID refundId = UUID.randomUUID();
        LedgerPosting posting = LedgerPosting.forRefund(PAYMENT_ID, refundId, MERCHANT_ID, new BigDecimal("40.00"),
                "AZN");

        List<LedgerEntry> entries = posting.toEntries(NOW);

        assertThat(entries).extracting(LedgerEntry::getAccount, LedgerEntry::getDirection).containsExactly(
                tuple(LedgerAccount.MERCHANT_PAYABLE, EntryDirection.DEBIT),
                tuple(LedgerAccount.CUSTOMER_FUNDS_CLEARING, EntryDirection.CREDIT));
        assertThat(entries).allSatisfy(entry -> {
            assertThat(entry.getReferenceType()).isEqualTo(LedgerReferenceType.REFUND);
            assertThat(entry.getReferenceId()).isEqualTo(refundId);
        });
    }

    @Test
    void rejectsUnbalancedPosting() {
        List<LedgerPosting.Line> lines = List.of(
                new LedgerPosting.Line(LedgerAccount.CUSTOMER_FUNDS_CLEARING, EntryDirection.DEBIT,
                        new BigDecimal("100.00")),
                new LedgerPosting.Line(LedgerAccount.MERCHANT_PAYABLE, EntryDirection.CREDIT,
                        new BigDecimal("99.99")));

        assertThatThrownBy(() -> new LedgerPosting(UUID.randomUUID(), PAYMENT_ID, MERCHANT_ID,
                LedgerReferenceType.PAYMENT_CAPTURE, PAYMENT_ID, "AZN", lines))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("not balanced");
    }

    @Test
    void rejectsNonPositiveLineAmount() {
        assertThatThrownBy(() -> new LedgerPosting.Line(LedgerAccount.MERCHANT_PAYABLE, EntryDirection.CREDIT,
                BigDecimal.ZERO)).isInstanceOf(IllegalArgumentException.class);
    }
}
