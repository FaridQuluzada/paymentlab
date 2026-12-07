package com.paymentlab.common.error;

import java.util.List;
import org.springframework.http.HttpStatus;

public abstract class BusinessException extends RuntimeException {

    private final HttpStatus status;
    private final ErrorCode code;
    private final transient List<ApiError.Detail> details;

    protected BusinessException(HttpStatus status, ErrorCode code, String message) {
        this(status, code, message, List.of());
    }

    protected BusinessException(HttpStatus status, ErrorCode code, String message, List<ApiError.Detail> details) {
        super(message);
        this.status = status;
        this.code = code;
        this.details = List.copyOf(details);
    }

    public HttpStatus getStatus() {
        return status;
    }

    public ErrorCode getCode() {
        return code;
    }

    public List<ApiError.Detail> getDetails() {
        return details;
    }
}
