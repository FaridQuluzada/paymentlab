package com.paymentlab.payment;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.paymentlab.support.AbstractIntegrationTest;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PaymentLifecycleIntegrationTest extends AbstractIntegrationTest {

    @Test
    void authorizesPaymentForActiveMerchant() throws Exception {
        UUID merchantId = registerMerchant();

        JsonNode payment = authorize(merchantId, "100.00");
        JsonNode fetched = getJson("/api/payments/" + id(payment), 200);

        assertThat(fetched.get("status").asText()).isEqualTo("AUTHORIZED");
        assertThat(fetched.get("merchantId").asText()).isEqualTo(merchantId.toString());
        assertThat(decimal(fetched.get("amount"))).isEqualByComparingTo("100.00");
        assertThat(fetched.get("currency").asText()).isEqualTo("AZN");
        assertThat(fetched.get("description").asText()).isEqualTo("Integration test purchase");
        assertThat(fetched.get("providerReference").asText()).startsWith("SIM-");
        assertThat(decimal(fetched.get("refundedAmount"))).isEqualByComparingTo("0");
        assertThat(fetched.has("declineCode")).isFalse();
        assertThat(fetched.has("capturedAt")).isFalse();
    }

    @Test
    void everyValidRequestCreatesItsOwnPayment() throws Exception {
        UUID merchantId = registerMerchant();

        UUID first = id(authorize(merchantId, "25.00"));
        UUID second = id(authorize(merchantId, "25.00"));

        assertThat(second).isNotEqualTo(first);
        assertThat(getJson("/api/payments?merchantId=" + merchantId, 200).get("totalElements").asLong())
                .isEqualTo(2);
    }

    @Test
    void recordsProviderDeclineAsDeclinedPayment() throws Exception {
        UUID merchantId = registerMerchant();

        JsonNode payment = authorize(merchantId, "20.51");

        assertThat(payment.get("status").asText()).isEqualTo("DECLINED");
        assertThat(payment.get("declineCode").asText()).isEqualTo("INSUFFICIENT_FUNDS");
        assertThat(payment.has("providerReference")).isFalse();

        JsonNode error = postJson("/api/payments/" + id(payment) + "/capture", null, 409);
        assertThat(error.get("code").asText()).isEqualTo("INVALID_PAYMENT_STATE");
    }

    @Test
    void capturesAuthorizedPaymentOnlyOnce() throws Exception {
        UUID paymentId = id(authorize(registerMerchant(), "100.00"));

        JsonNode captured = postJson("/api/payments/" + paymentId + "/capture", null, 200);
        JsonNode secondAttempt = postJson("/api/payments/" + paymentId + "/capture", null, 409);

        assertThat(captured.get("status").asText()).isEqualTo("CAPTURED");
        assertThat(captured.has("capturedAt")).isTrue();
        assertThat(decimal(captured.get("refundableAmount"))).isEqualByComparingTo("100.00");
        assertThat(secondAttempt.get("code").asText()).isEqualTo("INVALID_PAYMENT_STATE");
        assertThat(secondAttempt.get("message").asText()).contains("CAPTURED");
    }

    @Test
    void cancelsAuthorizedPaymentAndBlocksLaterCapture() throws Exception {
        UUID paymentId = id(authorize(registerMerchant(), "100.00"));

        JsonNode cancelled = postJson("/api/payments/" + paymentId + "/cancel", null, 200);

        assertThat(cancelled.get("status").asText()).isEqualTo("CANCELLED");
        assertThat(cancelled.has("cancelledAt")).isTrue();
        assertThat(postJson("/api/payments/" + paymentId + "/capture", null, 409).get("code").asText())
                .isEqualTo("INVALID_PAYMENT_STATE");
        assertThat(postJson("/api/payments/" + paymentId + "/cancel", null, 409).get("code").asText())
                .isEqualTo("INVALID_PAYMENT_STATE");
    }

    @Test
    void cancellationIsRejectedAfterCapture() throws Exception {
        UUID paymentId = authorizeAndCapture(registerMerchant(), "100.00");

        JsonNode error = postJson("/api/payments/" + paymentId + "/cancel", null, 409);

        assertThat(error.get("code").asText()).isEqualTo("INVALID_PAYMENT_STATE");
        assertThat(getJson("/api/payments/" + paymentId, 200).get("status").asText()).isEqualTo("CAPTURED");
    }

    @Test
    void returnsNotFoundForUnknownPaymentOperations() throws Exception {
        UUID unknown = UUID.randomUUID();

        assertThat(getJson("/api/payments/" + unknown, 404).get("code").asText()).isEqualTo("RESOURCE_NOT_FOUND");
        assertThat(postJson("/api/payments/" + unknown + "/capture", null, 404).get("code").asText())
                .isEqualTo("RESOURCE_NOT_FOUND");
        assertThat(postJson("/api/payments/" + unknown + "/cancel", null, 404).get("code").asText())
                .isEqualTo("RESOURCE_NOT_FOUND");
    }

    @Test
    void listsTransactionHistoryNewestFirstWithPagingAndFilters() throws Exception {
        UUID merchantId = registerMerchant();
        UUID first = id(authorize(merchantId, "10.00"));
        UUID second = id(authorize(merchantId, "20.00"));
        UUID third = id(authorize(merchantId, "30.00"));
        postJson("/api/payments/" + second + "/capture", null, 200);

        JsonNode pageOne = getJson("/api/payments?merchantId=" + merchantId + "&size=2", 200);
        JsonNode pageTwo = getJson("/api/payments?merchantId=" + merchantId + "&size=2&page=1", 200);
        JsonNode capturedOnly = getJson("/api/payments?merchantId=" + merchantId + "&status=CAPTURED", 200);

        assertThat(pageOne.get("totalElements").asLong()).isEqualTo(3);
        assertThat(pageOne.get("totalPages").asInt()).isEqualTo(2);
        assertThat(pageOne.get("size").asInt()).isEqualTo(2);
        assertThat(pageOne.get("content")).extracting(node -> id(node)).containsExactly(third, second);
        assertThat(pageTwo.get("page").asInt()).isEqualTo(1);
        assertThat(pageTwo.get("content")).extracting(node -> id(node)).containsExactly(first);
        assertThat(capturedOnly.get("content")).extracting(node -> id(node)).containsExactly(second);
    }
}
