package dev.yapi.application.auth;

import dev.yapi.api.common.ErrorCode;
import dev.yapi.api.user.AuthApi.LoginRequest;
import dev.yapi.api.user.AuthApi.LoginResponse;
import dev.yapi.api.user.AuthApi.RegisterRequest;
import dev.yapi.api.user.AuthApi.UserResponse;
import dev.yapi.domain.common.AlreadyExistsException;
import dev.yapi.domain.common.DomainException;
import dev.yapi.domain.common.NotFoundException;
import dev.yapi.domain.common.ValidationException;
import dev.yapi.domain.user.User;
import dev.yapi.domain.user.UserRepository;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;

/**
 * 认证 + 用户管理 UseCase。
 *
 * <p>原 Node 工程密码使用 {@code sha1(password + sha1(passsalt))}；Java 版改用 BCrypt，
 * 既安全也简单；保留实体里的 {@code passsalt} 字段以兼容 schema（仅占位，不参与验证）。
 */
@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;

    public AuthService(UserRepository userRepository, JwtTokenService jwtTokenService) {
        this.userRepository = userRepository;
        this.passwordEncoder = new BCryptPasswordEncoder();
        this.jwtTokenService = jwtTokenService;
    }

    @Transactional
    public LoginResponse register(RegisterRequest req) {
        if (userRepository.existsByEmail(req.email())) {
            throw new AlreadyExistsException("email 已注册：" + req.email());
        }
        String passsalt = java.util.UUID.randomUUID().toString().replace("-", "");
        String hashed = passwordEncoder.encode(req.password());
        long now = Instant.now().getEpochSecond();
        User saved = userRepository.save(new User(
            null,
            req.username(),
            hashed,
            req.email(),
            passsalt,
            false,
            "member",
            "site",
            Instant.ofEpochSecond(now),
            Instant.ofEpochSecond(now)
        ));
        return loginAfterRegister(saved);
    }

    public LoginResponse login(LoginRequest req) {
        User user = userRepository.findByEmail(req.email())
            .orElseThrow(() -> new DomainException(ErrorCode.AUTH_FAILED, "账号或密码错误"));
        if (!passwordEncoder.matches(req.password(), user.password())) {
            throw new DomainException(ErrorCode.AUTH_FAILED, "账号或密码错误");
        }
        return issueToken(user);
    }

    public LoginResponse loginAfterRegister(User user) {
        return issueToken(user);
    }

    private LoginResponse issueToken(User user) {
        Map<String, Object> claims = new java.util.HashMap<>();
        claims.put("uid", user.id());
        claims.put("role", user.role() == null ? "member" : user.role());
        claims.put("email", user.email());
        String token = jwtTokenService.generate(claims, user.id());
        long ttl = jwtTokenService.ttlSeconds();
        return new LoginResponse(token, ttl, toResponse(user));
    }

    public UserResponse me(long uid) {
        User u = userRepository.findById(uid)
            .orElseThrow(() -> new NotFoundException("用户不存在: " + uid));
        return toResponse(u);
    }

    @Transactional
    public UserResponse updateProfile(long uid, String username, String email) {
        User u = userRepository.findById(uid)
            .orElseThrow(() -> new NotFoundException("用户不存在: " + uid));
        if (email != null && !email.equals(u.email()) && userRepository.existsByEmail(email)) {
            throw new AlreadyExistsException("email 已被占用：" + email);
        }
        User updated = new User(
            u.id(),
            username != null ? username : u.username(),
            u.password(),
            u.passsalt(),
            email != null ? email : u.email(),
            u.study(),
            u.role(),
            u.type(),
            u.addTime(),
            Instant.now()
        );
        userRepository.update(updated);
        return toResponse(updated);
    }

    @Transactional
    public void changePassword(long uid, String oldPassword, String newPassword) {
        User u = userRepository.findById(uid)
            .orElseThrow(() -> new NotFoundException("用户不存在: " + uid));
        if (!passwordEncoder.matches(oldPassword, u.password())) {
            throw new ValidationException("旧密码不正确");
        }
        userRepository.updatePassword(uid, passwordEncoder.encode(newPassword));
    }

    public void debugAfterChangePassword(long uid) {
        User u = userRepository.findById(uid).orElse(null);
        System.out.println("[DEBUG afterChangePassword] findById(" + uid + ")=" + (u == null ? "null" : ("id=" + u.id() + " email='" + u.email() + "'")));
        System.out.println("[DEBUG afterChangePassword] findByEmail('" + (u == null ? "?" : u.email()) + "')=" + userRepository.findByEmail(u == null ? "" : u.email()));
    }

    @Transactional
    public void markStudy(long uid) {
        userRepository.updateStudy(uid, true);
    }

    public static UserResponse toResponse(User u) {
        return new UserResponse(
            u.id(),
            u.username(),
            u.email(),
            u.role(),
            u.type(),
            u.study(),
            u.addTime() == null ? null : u.addTime().getEpochSecond(),
            u.upTime() == null ? null : u.upTime().getEpochSecond()
        );
    }

    /** 暴露给 installer：明文密码 → BCrypt hash。 */
    public String encodePassword(String raw) {
        return passwordEncoder.encode(raw);
    }
}
