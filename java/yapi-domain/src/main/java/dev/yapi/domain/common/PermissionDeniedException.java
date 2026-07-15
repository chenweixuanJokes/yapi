package dev.yapi.domain.common;

import dev.yapi.api.common.ErrorCode;

public class PermissionDeniedException extends DomainException {
    public PermissionDeniedException(String detail) {
        super(ErrorCode.AUTH_PERMISSION_DENIED, detail);
    }
}
