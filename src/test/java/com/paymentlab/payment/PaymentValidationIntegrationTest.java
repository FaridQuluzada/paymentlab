package com.paymentlab.payment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.paymentlab.support.AbstractIntegrationTest;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PaymentValidationIntegrationTest extends AbstractIntegrationTest {

    @Test
    void rejectsRequestWithInvalidFields() throws Exception {
        Map<String, Object> request = paymentRequest(UUID.randomUUID(), "-5.00", "AZ");
        request.remove("merchantId");

        JsonNode error = postJson("/api/payments", request, 400);

        assertThat(error.get("code").asText()).isEqualTo("VALIDATION_FAILED");
        assertThat(error.get("message").asText()).isEqualTo("Request validation failed");
        assertThat(error.get("path").asText()).isEqualTo("/api/payments");
        assertThat(error.has("timestamp")).isTrue();
        assertThat(error.get("details")).extracting(detail -> detail.get("field").asText())
                .containsExactlyInAnyOrder("merchantId", "amount", "currency");
    }

    @Test
    void rejectsAmountWithMoreThanTwoDecimals() throws Exception {
        JsonNode error = postJson("/api/payments", paymentRequest(registerMerchant(), "10.001", "AZN"), 400);

        assertThat(error.get("details")).extracting(detail -> detail.get("field").asText())
                .containsExactly("amount");
    }

    @Test
    void rejectsMalformedJsonAndInvalidIdentifiers() throws Exception {
        JsonNode malformed = postJson("/api/payments", "{\"merchantId\": ", 400);
        JsonNode invalidId = getJson("/api/payments/not-a-uuid", 400);
        JsonNode invalidStatus = getJson("/api/payments?status=UNKNOWN", 400);

        assertThat(malformed.get("code").asText()).isEqualTo("MALFORMED_REQUEST");
        assertThat(invalidId.get("code").asText()).isEqualTo("VALIDATION_FAILED");
        assertThat(invalidId.get("details").get(0).get("field").asText()).isEqualTo("id");
        assertThat(invalidStatus.get("details").get(0).get("field").asText()).isEqualTo("status");
    }

    @Test
    void rejectsInvalidPagingParameters() throws Exception {
        JsonNode error = getJson("/api/payments?size=500&page=-1", 400);

        assertThat(error.get("code").asText()).isEqualTo("VALIDATION_FAILED");
        assertThat(error.get("details")).extracting(detail -> detail.get("field").asText())
                .containsExactlyInAnyOrder("page", "size");
    }

    @Test
    void usesStructuredErrorsForFrameworkLevelFailures() throws Exception {
        mockMvc.perform(put("/api/payments"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"))
                .andExpect(jsonPath("$.status").value(405));
        assertThat(getJson("/api/unknown", 404).get("code").asText()).isEqualTo("RESOURCE_NOT_FOUND");
    }

    @Test
    void rejectsPaymentForUnknownMerchant() throws Exception {
        JsonNode error = postJson("/api/payments", paymentRequest(UUID.randomUUID(), "10.00", "AZN"), 404);

        assertThat(error.get("code").asText()).isEqualTo("RESOURCE_NOT_FOUND");
        assertThat(error.get("message").asText()).startsWith("Merchant");
    }

    @Test
    void rejectsCurrencyNotSupportedByMerchant() throws Exception {
        UUID merchantId = registerMerchant();

        JsonNode error = postJson("/api/payments", paymentRequest(merchantId, "10.00", "EUR"), 422);

        assertThat(error.get("code").asText()).isEqualTo("RISK_REJECTED");
        assertThat(error.get("details")).extracting(detail -> detail.get("code").asText())
                .containsExactly("UNSUPPORTED_CURRENCY");
        assertThat(getJson("/api/payments?merchantId=" + merchantId, 200).get("totalElements").asLong()).isZero();
    }

    @Test
    void enforcesPerTransactionLimit() throws Exception {
        UUID merchantId = registerMerchant();

        JsonNode atLimit = authorize(merchantId, "1000.00");
        JsonNode aboveLimit = postJson("/api/payments", paymentRequest(merchantId, "1000.01", "AZN"), 422);

        assertThat(atLimit.get("status").asText()).isEqualTo("AUTHORIZED");
        assertThat(aboveLimit.get("details")).extracting(detail -> detail.get("code").asText())
                .containsExactly("TRANSACTION_LIMIT_EXCEEDED");
    }

    @Test
    void enforcesDailyLimitPerCurrencyAndIgnoresCancelledPayments() throws Exception {
        UUID merchantId = registerMerchant(body -> {
            body.put("perTransactionLimit", "100.00");
            body.put("dailyLimit", "250.00");
        });
        UUID first = id(authorize(merchantId, "100.00"));
        authorize(merchantId, "100.00");

        JsonNode rejected = postJson("/api/payments", paymentRequest(merchantId, "100.00", "AZN"), 422);
        JsonNode otherCurrency = postJson("/api/payments", paymentRequest(merchantId, "100.00", "USD"), 201);

        assertThat(rejected.get("details")).extracting(detail -> detail.get("code").asText())
                .containsExactly("DAILY_LIMIT_EXCEEDED");
        assertThat(rejected.get("details").get(0).get("message").asText()).contains("50.00 AZN");
        assertThat(otherCurrency.get("status").asText()).isEqualTo("AUTHORIZED");

        postJson("/api/payments/" + first + "/cancel", null, 200);
        assertThat(authorize(merchantId, "100.00").get("status").asText()).isEqualTo("AUTHORIZED");
    }

    @Test
    void appliesHighValueThresholdUnlessMerchantIsEnabled() throws Exception {
        UUID restricted = registerMerchant(body -> {
            body.put("perTransactionLimit", "50000.00");
            body.put("dailyLimit", "100000.00");
        });
        UUID enabled = registerMerchant(body -> {
            body.put("perTransactionLimit", "50000.00");
            body.put("dailyLimit", "100000.00");
            body.put("highValueAllowed", true);
        });

        JsonNode rejected = postJson("/api/payments", paymentRequest(restricted, "10000.00", "AZN"), 422);

        assertThat(rejected.get("details")).extracting(detail -> detail.get("code").asText())
                .containsExactly("HIGH_VALUE_TRANSACTION");
        assertThat(authorize(restricted, "9999.99").get("status").asText()).isEqualTo("AUTHORIZED");
        assertThat(authorize(enabled, "10000.00").get("status").asText()).isEqualTo("AUTHORIZED");
    }

    @Test
    void appliesMerchantSpecificPaymentRules() throws Exception {
        UUID merchantId = registerMerchant(body -> {
            body.put("minTransactionAmount", "10.00");
            body.put("descriptionRequired", true);
            body.put("supportedCurrencies", List.of("AZN"));
        });
        Map<String, Object> request = paymentRequest(merchantId, "9.99", "AZN");
        request.remove("description");

        JsonNode error = postJson("/api/payments", request, 422);

        assertThat(error.get("code").asText()).isEqualTo("MERCHANT_RULE_VIOLATION");
        assertThat(error.get("details")).extracting(detail -> detail.get("field").asText())
                .containsExactly("amount", "description");
        assertThat(authorize(merchantId, "10.00").get("status").asText()).isEqualTo("AUTHORIZED");
    }
}
