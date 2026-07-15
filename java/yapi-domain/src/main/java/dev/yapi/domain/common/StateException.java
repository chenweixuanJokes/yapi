package dev.yapi.domain.common;

import dev.yapi.api.common.ErrorCode;

public class StateException extends DomainException {
    public StateException(String detail) {
        super(ErrorCode.STATE_CONFLICT, detail);
    }
}
