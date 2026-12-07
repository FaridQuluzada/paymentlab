package com.paymentlab.ledger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.paymentlab.support.AbstractIntegrationTest;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;

class LedgerIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void authorizationAndCancellationCreateNoLedgerEntries() throws Exception {
        UUID paymentId = id(authorize(registerMerchant(), "75.00"));
        postJson("/api/payments/" + paymentId + "/cancel", null, 200);

        assertThat(getJson("/api/payments/" + paymentId + "/ledger", 200)).isEmpty();
    }

    @Test
    void captureCreatesBalancedDebitAndCredit() throws Exception {
        UUID merchantId = registerMerchant();
        UUID paymentId = authorizeAndCapture(merchantId, "300.00");

        JsonNode entries = getJson("/api/payments/" + paymentId + "/ledger", 200);

        assertThat(entries).hasSize(2);
        assertThat(entries).allSatisfy(entry -> {
            assertThat(entry.get("paymentId").asText()).isEqualTo(paymentId.toString());
            assertThat(entry.get("merchantId").asText()).isEqualTo(merchantId.toString());
            assertThat(entry.get("referenceType").asText()).isEqualTo("PAYMENT_CAPTURE");
            assertThat(entry.get("referenceId").asText()).isEqualTo(paymentId.toString());
            assertThat(entry.get("currency").asText()).isEqualTo("AZN");
            assertThat(decimal(entry.get("amount"))).isEqualByComparingTo("300.00");
        });
        assertThat(entries.get(0).get("operationId")).isEqualTo(entries.get(1).get("operationId"));
        assertThat(entries.get(0).get("direction").asText()).isEqualTo("DEBIT");
        assertThat(entries.get(0).get("account").asText()).isEqualTo("CUSTOMER_FUNDS_CLEARING");
        assertThat(entries.get(1).get("direction").asText()).isEqualTo("CREDIT");
        assertThat(entries.get(1).get("account").asText()).isEqualTo("MERCHANT_PAYABLE");
    }

    @Test
    void refundsAddCompensatingEntriesAndEveryOperationStaysBalanced() throws Exception {
        UUID paymentId = authorizeAndCapture(registerMerchant(), "300.00");
        UUID firstRefund = id(refund(paymentId, "100.00", 201));
        UUID secondRefund = id(refund(paymentId, "50.00", 201));

        JsonNode entries = getJson("/api/payments/" + paymentId + "/ledger", 200);

        assertThat(entries).hasSize(6);
        Map<String, BigDecimal> balanceByOperation = new HashMap<>();
        Map<String, BigDecimal> merchantPayable = new HashMap<>();
        for (JsonNode entry : entries) {
            BigDecimal signed = "DEBIT".equals(entry.get("direction").asText())
                    ? decimal(entry.get("amount"))
                    : decimal(entry.get("amount")).negate();
            balanceByOperation.merge(entry.get("operationId").asText(), signed, BigDecimal::add);
            if ("MERCHANT_PAYABLE".equals(entry.get("account").asText())) {
                merchantPayable.merge("net", signed.negate(), BigDecimal::add);
            }
        }
        assertThat(balanceByOperation).hasSize(3);
        assertThat(balanceByOperation.values()).allSatisfy(balance -> assertThat(balance).isEqualByComparingTo("0"));
        assertThat(merchantPayable.get("net")).isEqualByComparingTo("150.00");

        assertThat(entries).filteredOn(entry -> "REFUND".equals(entry.get("referenceType").asText()))
                .hasSize(4)
                .extracting(entry -> entry.get("referenceId").asText())
                .containsOnly(firstRefund.toString(), secondRefund.toString());
        assertThat(entries).filteredOn(entry -> firstRefund.toString().equals(entry.get("referenceId").asText()))
                .extracting(entry -> entry.get("account").asText() + ":" + entry.get("direction").asText())
                .containsExactly("MERCHANT_PAYABLE:DEBIT", "CUSTOMER_FUNDS_CLEARING:CREDIT");
    }

    @Test
    void rejectedRefundLeavesLedgerUntouched() throws Exception {
        UUID paymentId = authorizeAndCapture(registerMerchant(), "40.00");

        refund(paymentId, "40.01", 422);

        assertThat(getJson("/api/payments/" + paymentId + "/ledger", 200)).hasSize(2);
    }

    @Test
    void ledgerEntriesCannotBeUpdatedOrDeleted() throws Exception {
        UUID paymentId = authorizeAndCapture(registerMerchant(), "40.00");

        assertThatThrownBy(() -> jdbcTemplate.update(
                "update ledger_entries set amount = amount + 1 where payment_id = ?", paymentId))
                .isInstanceOf(DataAccessException.class)
                .hasMessageContaining("append-only");
        assertThatThrownBy(() -> jdbcTemplate.update("delete from ledger_entries where payment_id = ?", paymentId))
                .isInstanceOf(DataAccessException.class)
                .hasMessageContaining("append-only");
        assertThat(getJson("/api/payments/" + paymentId + "/ledger", 200)).hasSize(2);
    }
}
