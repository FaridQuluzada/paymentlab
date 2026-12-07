package com.paymentlab.configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class OpenApiConfiguration {

    @Bean
    public OpenAPI paymentLabOpenApi() {
        return new OpenAPI().info(new Info()
                .title("PaymentLab API")
                .version("0.1.0")
                .description("Educational payment processing backend: merchants, payments, refunds, ledger "
                        + "and payment lifecycle notifications."));
    }
}
