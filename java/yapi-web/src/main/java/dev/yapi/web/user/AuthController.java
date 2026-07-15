package dev.yapi.web.user;

import dev.yapi.api.user.AuthApi;
import dev.yapi.api.user.AuthApi.ChangePasswordRequest;
import dev.yapi.api.user.AuthApi.LoginRequest;
import dev.yapi.api.user.AuthApi.LoginResponse;
import dev.yapi.api.user.AuthApi.RegisterRequest;
import dev.yapi.api.user.AuthApi.UpdateUserRequest;
import dev.yapi.api.user.AuthApi.UserResponse;
import dev.yapi.application.auth.AuthService;
import dev.yapi.application.auth.CurrentUser;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Auth", description = "认证与当前用户")
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest req) {
        return authService.login(req);
    }

    @PostMapping("/register")
    public LoginResponse register(@Valid @RequestBody RegisterRequest req) {
        return authService.register(req);
    }

    @GetMapping("/me")
    public UserResponse me() {
        return authService.me(CurrentUser.requireUid());
    }

    @PutMapping("/me")
    public UserResponse updateMe(@Valid @RequestBody UpdateUserRequest req) {
        return authService.updateProfile(CurrentUser.requireUid(), req.username(), req.email());
    }

    @PutMapping("/me/password")
    public ResponseEntity<Void> changePassword(@Valid @RequestBody ChangePasswordRequest req) {
        authService.changePassword(CurrentUser.requireUid(), req.oldPassword(), req.newPassword());
        return ResponseEntity.noContent().build();
    }
}
