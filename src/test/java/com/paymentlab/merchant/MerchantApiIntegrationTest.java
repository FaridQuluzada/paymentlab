package com.paymentlab.merchant;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.paymentlab.support.AbstractIntegrationTest;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class MerchantApiIntegrationTest extends AbstractIntegrationTest {

    @Test
    void registersMerchantWithDefaultsAndReturnsIt() throws Exception {
        Map<String, Object> request = merchantRequest();

        JsonNode created = postJson("/api/merchants", request, 201);
        JsonNode fetched = getJson("/api/merchants/" + id(created), 200);

        assertThat(fetched.get("name").asText()).isEqualTo(request.get("name"));
        assertThat(fetched.get("status").asText()).isEqualTo("ACTIVE");
        assertThat(fetched.get("supportedCurrencies")).extracting(JsonNode::asText).containsExactly("AZN", "USD");
        assertThat(decimal(fetched.get("perTransactionLimit"))).isEqualByComparingTo("1000.00");
        assertThat(decimal(fetched.get("dailyLimit"))).isEqualByComparingTo("5000.00");
        assertThat(decimal(fetched.get("minTransactionAmount"))).isEqualByComparingTo("0");
        assertThat(fetched.get("descriptionRequired").asBoolean()).isFalse();
        assertThat(fetched.get("partialRefundsAllowed").asBoolean()).isTrue();
        assertThat(fetched.get("highValueAllowed").asBoolean()).isFalse();
    }

    @Test
    void rejectsDuplicateMerchantName() throws Exception {
        Map<String, Object> request = merchantRequest();
        postJson("/api/merchants", request, 201);

        JsonNode error = postJson("/api/merchants", request, 409);

        assertThat(error.get("code").asText()).isEqualTo("MERCHANT_ALREADY_EXISTS");
    }

    @Test
    void rejectsInvalidRegistrationWithFieldErrors() throws Exception {
        Map<String, Object> request = merchantRequest();
        request.put("name", " ");
        request.put("supportedCurrencies", List.of("AZN", "XXA1"));
        request.put("perTransactionLimit", "9000.00");
        request.put("dailyLimit", "5000.00");

        JsonNode error = postJson("/api/merchants", request, 400);

        assertThat(error.get("code").asText()).isEqualTo("VALIDATION_FAILED");
        assertThat(error.get("status").asInt()).isEqualTo(400);
        assertThat(error.get("path").asText()).isEqualTo("/api/merchants");
        assertThat(error.get("details")).extracting(detail -> detail.get("field").asText())
                .contains("name", "perTransactionLimitWithinDailyLimit")
                .anyMatch(field -> field.startsWith("supportedCurrencies"));
    }

    @Test
    void returnsNotFoundForUnknownMerchant() throws Exception {
        JsonNode error = getJson("/api/merchants/" + UUID.randomUUID(), 404);

        assertThat(error.get("code").asText()).isEqualTo("RESOURCE_NOT_FOUND");
    }

    @Test
    void deactivatedMerchantCannotAcceptPaymentsUntilReactivated() throws Exception {
        UUID merchantId = registerMerchant();

        JsonNode deactivated = patchJson("/api/merchants/" + merchantId + "/status", Map.of("status", "INACTIVE"),
                200);
        JsonNode rejected = postJson("/api/payments", paymentRequest(merchantId, "10.00", "AZN"), 422);

        assertThat(deactivated.get("status").asText()).isEqualTo("INACTIVE");
        assertThat(rejected.get("code").asText()).isEqualTo("RISK_REJECTED");
        assertThat(rejected.get("details")).extracting(detail -> detail.get("code").asText())
                .containsExactly("MERCHANT_INACTIVE");

        patchJson("/api/merchants/" + merchantId + "/status", Map.of("status", "ACTIVE"), 200);
        assertThat(authorize(merchantId, "10.00").get("status").asText()).isEqualTo("AUTHORIZED");
    }

    @Test
    void seededMerchantsAreAvailable() throws Exception {
        JsonNode electronics = getJson("/api/merchants/11111111-1111-4111-8111-111111111111", 200);
        JsonNode books = getJson("/api/merchants/44444444-4444-4444-8444-444444444444", 200);
        JsonNode all = getJson("/api/merchants", 200);

        assertThat(electronics.get("name").asText()).isEqualTo("Baku Electronics");
        assertThat(electronics.get("supportedCurrencies")).extracting(JsonNode::asText)
                .containsExactly("AZN", "USD");
        assertThat(books.get("status").asText()).isEqualTo("INACTIVE");
        assertThat(all).extracting(merchant -> merchant.get("name").asText())
                .contains("Baku Electronics", "Caspian Travel", "Nizami Coffee", "Old Town Books");
    }
}
