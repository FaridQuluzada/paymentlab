package com.paymentlab.support;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
public abstract class AbstractIntegrationTest {

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected ObjectMapper objectMapper;

    protected JsonNode postJson(String url, Object body, int expectedStatus) throws Exception {
        MockHttpServletRequestBuilder request = post(url);
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(asJson(body));
        }
        return execute(request, expectedStatus);
    }

    protected JsonNode patchJson(String url, Object body, int expectedStatus) throws Exception {
        return execute(patch(url).contentType(MediaType.APPLICATION_JSON).content(asJson(body)), expectedStatus);
    }

    protected JsonNode getJson(String url, int expectedStatus) throws Exception {
        return execute(get(url), expectedStatus);
    }

    protected UUID registerMerchant() throws Exception {
        return registerMerchant(body -> { });
    }

    protected UUID registerMerchant(Consumer<Map<String, Object>> customizer) throws Exception {
        Map<String, Object> body = merchantRequest();
        customizer.accept(body);
        return id(postJson("/api/merchants", body, 201));
    }

    protected Map<String, Object> merchantRequest() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", "Test Merchant " + UUID.randomUUID());
        body.put("supportedCurrencies", List.of("AZN", "USD"));
        body.put("perTransactionLimit", "1000.00");
        body.put("dailyLimit", "5000.00");
        return body;
    }

    protected Map<String, Object> paymentRequest(UUID merchantId, String amount, String currency) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("merchantId", merchantId);
        body.put("amount", new BigDecimal(amount));
        body.put("currency", currency);
        body.put("description", "Integration test purchase");
        return body;
    }

    protected JsonNode authorize(UUID merchantId, String amount) throws Exception {
        return postJson("/api/payments", paymentRequest(merchantId, amount, "AZN"), 201);
    }

    protected UUID authorizeAndCapture(UUID merchantId, String amount) throws Exception {
        UUID paymentId = id(authorize(merchantId, amount));
        postJson("/api/payments/" + paymentId + "/capture", null, 200);
        return paymentId;
    }

    protected JsonNode refund(UUID paymentId, String amount, int expectedStatus) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        if (amount != null) {
            body.put("amount", new BigDecimal(amount));
        }
        body.put("reason", "Integration test refund");
        return postJson("/api/payments/" + paymentId + "/refunds", body, expectedStatus);
    }

    protected static UUID id(JsonNode node) {
        return UUID.fromString(node.get("id").asText());
    }

    protected static BigDecimal decimal(JsonNode node) {
        return new BigDecimal(node.asText());
    }

    private JsonNode execute(MockHttpServletRequestBuilder request, int expectedStatus) throws Exception {
        MockHttpServletResponse response = mockMvc.perform(request).andReturn().getResponse();
        String content = response.getContentAsString();
        assertThat(response.getStatus()).as("HTTP status for response body %s", content).isEqualTo(expectedStatus);
        return content.isEmpty() ? objectMapper.nullNode() : objectMapper.readTree(content);
    }

    private String asJson(Object body) throws Exception {
        return body instanceof String raw ? raw : objectMapper.writeValueAsString(body);
    }
}
