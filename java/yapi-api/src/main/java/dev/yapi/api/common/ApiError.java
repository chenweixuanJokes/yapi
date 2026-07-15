package dev.yapi.api.common;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.net.URI;
import java.time.Instant;

/**
 * RFC 9457 Problem Details 响应体。
 * <p>失败响应统一使用此格式：HTTP 4xx/5xx + 此 body。
 *
 * <pre>
 * {
 *   "type": "https://yapi.dev/errors/auth-required",
 *   "title": "未登录或登录态已过期",
 *   "status": 401,
 *   "detail": "请先调用 POST /api/v1/auth/login",
 *   "instance": "/api/v1/users/me",
 *   "code": "AUTH_REQUIRED",
 *   "timestamp": "2026-07-06T11:24:00Z"
 * }
 * </pre>
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiError(
    @JsonProperty("type") URI type,
    @JsonProperty("title") String title,
    @JsonProperty("status") int status,
    @JsonProperty("detail") String detail,
    @JsonProperty("instance") String instance,
    @JsonProperty("code") String code,
    @JsonProperty("timestamp") Instant timestamp,
    @JsonProperty("errors") Object errors
) {

    public static ApiError of(ErrorCode errorCode, String detail, String instance) {
        return new ApiError(
            URI.create("https://yapi.dev/errors/" + errorCode.code().toLowerCase().replace('_', '-')),
            errorCode.defaultTitle(),
            errorCode.httpStatus(),
            detail,
            instance,
            errorCode.code(),
            Instant.now(),
            null
        );
    }

    public static ApiError of(ErrorCode errorCode, String detail, String instance, Object errors) {
        return new ApiError(
            URI.create("https://yapi.dev/errors/" + errorCode.code().toLowerCase().replace('_', '-')),
            errorCode.defaultTitle(),
            errorCode.httpStatus(),
            detail,
            instance,
            errorCode.code(),
            Instant.now(),
            errors
        );
    }
}
