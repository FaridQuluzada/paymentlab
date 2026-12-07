package com.paymentlab.refund;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.paymentlab.support.AbstractIntegrationTest;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RefundIntegrationTest extends AbstractIntegrationTest {

    @Test
    void fullRefundWithoutAmountRefundsEverything() throws Exception {
        UUID paymentId = authorizeAndCapture(registerMerchant(), "120.00");

        JsonNode refund = postJson("/api/payments/" + paymentId + "/refunds", null, 201);
        JsonNode payment = getJson("/api/payments/" + paymentId, 200);

        assertThat(refund.get("type").asText()).isEqualTo("FULL");
        assertThat(decimal(refund.get("amount"))).isEqualByComparingTo("120.00");
        assertThat(refund.get("paymentId").asText()).isEqualTo(paymentId.toString());
        assertThat(payment.get("status").asText()).isEqualTo("REFUNDED");
        assertThat(decimal(payment.get("refundedAmount"))).isEqualByComparingTo("120.00");
        assertThat(decimal(payment.get("refundableAmount"))).isEqualByComparingTo("0");
    }

    @Test
    void partialRefundsAccumulateAndKeepHistory() throws Exception {
        UUID paymentId = authorizeAndCapture(registerMerchant(), "100.00");

        JsonNode first = refund(paymentId, "30.00", 201);
        JsonNode afterFirst = getJson("/api/payments/" + paymentId, 200);
        JsonNode second = refund(paymentId, "70.00", 201);
        JsonNode afterSecond = getJson("/api/payments/" + paymentId, 200);
        JsonNode history = getJson("/api/payments/" + paymentId + "/refunds", 200);

        assertThat(first.get("type").asText()).isEqualTo("PARTIAL");
        assertThat(afterFirst.get("status").asText()).isEqualTo("PARTIALLY_REFUNDED");
        assertThat(decimal(afterFirst.get("refundableAmount"))).isEqualByComparingTo("70.00");
        assertThat(afterSecond.get("status").asText()).isEqualTo("REFUNDED");
        assertThat(history).hasSize(2);
        assertThat(history).extracting(node -> id(node)).containsExactly(id(first), id(second));
        assertThat(history).extracting(node -> decimal(node.get("amount")).setScale(2).toPlainString())
                .containsExactly("30.00", "70.00");
        assertThat(history.get(0).get("reason").asText()).isEqualTo("Integration test refund");
    }

    @Test
    void refundCannotExceedRemainingRefundableAmount() throws Exception {
        UUID paymentId = authorizeAndCapture(registerMerchant(), "100.00");
        refund(paymentId, "60.00", 201);

        JsonNode error = refund(paymentId, "40.01", 422);
        JsonNode payment = getJson("/api/payments/" + paymentId, 200);

        assertThat(error.get("code").asText()).isEqualTo("REFUND_AMOUNT_EXCEEDED");
        assertThat(error.get("message").asText()).contains("40.00 AZN");
        assertThat(decimal(payment.get("refundedAmount"))).isEqualByComparingTo("60.00");
        assertThat(getJson("/api/payments/" + paymentId + "/refunds", 200)).hasSize(1);
    }

    @Test
    void onlyCapturedPaymentsCanBeRefunded() throws Exception {
        UUID merchantId = registerMerchant();
        UUID authorized = id(authorize(merchantId, "50.00"));
        UUID cancelled = id(authorize(merchantId, "50.00"));
        postJson("/api/payments/" + cancelled + "/cancel", null, 200);
        UUID refunded = authorizeAndCapture(merchantId, "50.00");
        refund(refunded, null, 201);

        assertThat(refund(authorized, "10.00", 409).get("code").asText()).isEqualTo("INVALID_PAYMENT_STATE");
        assertThat(refund(cancelled, "10.00", 409).get("code").asText()).isEqualTo("INVALID_PAYMENT_STATE");
        assertThat(refund(refunded, "10.00", 409).get("code").asText()).isEqualTo("INVALID_PAYMENT_STATE");
    }

    @Test
    void validatesRefundRequestAndUnknownPayment() throws Exception {
        UUID paymentId = authorizeAndCapture(registerMerchant(), "50.00");
        UUID unknown = UUID.randomUUID();

        JsonNode invalid = postJson("/api/payments/" + paymentId + "/refunds", Map.of("amount", -1), 400);

        assertThat(invalid.get("code").asText()).isEqualTo("VALIDATION_FAILED");
        assertThat(invalid.get("details").get(0).get("field").asText()).isEqualTo("amount");
        assertThat(refund(unknown, "10.00", 404).get("code").asText()).isEqualTo("RESOURCE_NOT_FOUND");
        assertThat(getJson("/api/payments/" + unknown + "/refunds", 404).get("code").asText())
                .isEqualTo("RESOURCE_NOT_FOUND");
    }

    @Test
    void merchantCanRestrictRefundsToFullAmountOnly() throws Exception {
        UUID merchantId = registerMerchant(body -> body.put("partialRefundsAllowed", false));
        UUID paymentId = authorizeAndCapture(merchantId, "80.00");

        JsonNode error = refund(paymentId, "20.00", 422);
        JsonNode full = refund(paymentId, "80.00", 201);

        assertThat(error.get("code").asText()).isEqualTo("PARTIAL_REFUND_NOT_ALLOWED");
        assertThat(full.get("type").asText()).isEqualTo("FULL");
        assertThat(getJson("/api/payments/" + paymentId, 200).get("status").asText()).isEqualTo("REFUNDED");
    }
}
