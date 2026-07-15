package dev.yapi.api.user;

import dev.yapi.api.common.ErrorCode;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/**
 * 认证相关请求/响应 DTO。
 */
public final class AuthApi {

    private AuthApi() {}

    @Schema(name = "LoginRequest")
    public record LoginRequest(
        @NotBlank @Email String email,
        @NotBlank String password
    ) {}

    @Schema(name = "RegisterRequest")
    public record RegisterRequest(
        @NotBlank String username,
        @NotBlank @Email String email,
        @NotBlank @jakarta.validation.constraints.Size(min = 6, max = 64) String password
    ) {}

    @Schema(name = "LoginResponse")
    public record LoginResponse(
        String token,
        long expiresIn,
        UserResponse user
    ) {}

    @Schema(name = "UserResponse")
    public record UserResponse(
        Long id,
        String username,
        String email,
        String role,
        String type,
        Boolean study,
        Long addTime,
        Long upTime
    ) {}

    @Schema(name = "ChangePasswordRequest")
    public record ChangePasswordRequest(
        @NotBlank String oldPassword,
        @NotBlank @jakarta.validation.constraints.Size(min = 6, max = 64) String newPassword
    ) {}

    @Schema(name = "UpdateUserRequest")
    public record UpdateUserRequest(
        String username,
        @Email String email
    ) {}

    public static ErrorCode toErrorCode(String reason) {
        return switch (reason) {
            default -> ErrorCode.AUTH_FAILED;
        };
    }
}
