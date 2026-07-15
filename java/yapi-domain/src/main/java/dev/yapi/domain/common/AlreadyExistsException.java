package dev.yapi.domain.common;

import dev.yapi.api.common.ErrorCode;

public class AlreadyExistsException extends DomainException {
    public AlreadyExistsException(String detail) {
        super(ErrorCode.ALREADY_EXISTS, detail);
    }
}
