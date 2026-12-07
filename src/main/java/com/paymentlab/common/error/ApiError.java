package com.paymentlab.common.error;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.List;

public record ApiError(
        Instant timestamp,
        int status,
        ErrorCode code,
        String message,
        String path,
        List<Detail> details) {

    public ApiError {
        details = details == null ? List.of() : List.copyOf(details);
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Detail(String field, String code, String message) {

        public static Detail ofField(String field, String message) {
            return new Detail(field, null, message);
        }

        public static Detail ofCode(String code, String message) {
            return new Detail(null, code, message);
        }
    }
}
