package com.paymentlab.common.error;

import org.springframework.http.HttpStatus;

public class InvalidStateTransitionException extends BusinessException {

    public InvalidStateTransitionException(String message) {
        super(HttpStatus.CONFLICT, ErrorCode.INVALID_PAYMENT_STATE, message);
    }
}
