package dev.yapi.domain.common;

import dev.yapi.api.common.ErrorCode;

public class ValidationException extends DomainException {
    public ValidationException(String detail) {
        super(ErrorCode.VALIDATION_FAILED, detail);
    }
}
