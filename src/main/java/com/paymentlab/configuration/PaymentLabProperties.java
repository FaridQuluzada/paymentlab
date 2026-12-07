package com.paymentlab.configuration;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "paymentlab")
public record PaymentLabProperties(
        @Valid @NotNull Risk risk,
        @Valid @NotNull Provider provider,
        @Valid @NotNull Events events) {

    public record Risk(@NotNull @Positive BigDecimal highValueThreshold) {
    }

    public record Provider(Map<String, String> declineCodesByMinorUnits) {

        public Provider {
            declineCodesByMinorUnits = declineCodesByMinorUnits == null
                    ? Map.of()
                    : Map.copyOf(declineCodesByMinorUnits);
        }
    }

    public record Events(@NotBlank String topic, @Min(1) int partitions) {
    }
}
