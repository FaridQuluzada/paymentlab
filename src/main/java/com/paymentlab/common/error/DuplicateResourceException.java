package com.paymentlab.common.error;

import org.springframework.http.HttpStatus;

public class DuplicateResourceException extends BusinessException {

    public DuplicateResourceException(ErrorCode code, String message) {
        super(HttpStatus.CONFLICT, code, message);
    }
}
