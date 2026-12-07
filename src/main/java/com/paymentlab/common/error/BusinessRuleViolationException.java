package com.paymentlab.common.error;

import java.util.List;
import org.springframework.http.HttpStatus;

public class BusinessRuleViolationException extends BusinessException {

    public BusinessRuleViolationException(ErrorCode code, String message) {
        super(HttpStatus.UNPROCESSABLE_ENTITY, code, message);
    }

    public BusinessRuleViolationException(ErrorCode code, String message, List<ApiError.Detail> details) {
        super(HttpStatus.UNPROCESSABLE_ENTITY, code, message, details);
    }
}
