package dev.yapi.domain.common;

import dev.yapi.api.common.ErrorCode;

public class NotFoundException extends DomainException {
    public NotFoundException(String detail) {
        super(ErrorCode.NOT_FOUND, detail);
    }
}
