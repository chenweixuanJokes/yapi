package dev.yapi.web.user;

import dev.yapi.api.common.PageResponse;
import dev.yapi.api.user.AuthApi.UserResponse;
import dev.yapi.application.auth.AuthService;
import dev.yapi.application.auth.CurrentUser;
import dev.yapi.domain.common.PermissionDeniedException;
import dev.yapi.domain.user.Avatar;
import dev.yapi.domain.user.AvatarRepository;
import dev.yapi.domain.user.User;
import dev.yapi.domain.user.UserRepository;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Tag(name = "User", description = "用户管理（管理员）")
@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    private final UserRepository userRepository;
    private final AvatarRepository avatarRepository;

    public UserController(UserRepository userRepository, AvatarRepository avatarRepository) {
        this.userRepository = userRepository;
        this.avatarRepository = avatarRepository;
    }

    @GetMapping("/me")
    public UserResponse me() {
        return AuthService.toResponse(userRepository.findById(CurrentUser.requireUid())
            .orElseThrow(() -> new IllegalStateException("当前用户不存在")));
    }

    @GetMapping
    public PageResponse<UserResponse> list(
        @RequestParam(value = "keyword", required = false) String keyword,
        @RequestParam(value = "page", defaultValue = "1") int page,
        @RequestParam(value = "size", defaultValue = "20") int size
    ) {
        requireAdmin();
        if (keyword != null && !keyword.isBlank()) {
            List<User> users = userRepository.searchByKeyword(keyword);
            return PageResponse.of(users.stream().map(AuthService::toResponse).toList(), users.size(), page, size);
        }
        List<User> users = userRepository.listWithPaging(page, size);
        return PageResponse.of(users.stream().map(AuthService::toResponse).toList(), userRepository.count(), page, size);
    }

    @GetMapping("/{id}")
    public UserResponse get(@PathVariable("id") long id) {
        User u = userRepository.findById(id)
            .orElseThrow(() -> new dev.yapi.domain.common.NotFoundException("用户不存在"));
        return AuthService.toResponse(u);
    }

    @PutMapping("/me/study")
    public ResponseEntity<Void> markStudy() {
        userRepository.updateStudy(CurrentUser.requireUid(), true);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/me/avatar")
    public ResponseEntity<Avatar> uploadAvatar(@RequestBody Map<String, String> body) {
        long uid = CurrentUser.requireUid();
        String basecode = body.get("basecode");
        String type = body.getOrDefault("type", "image/png");
        if (basecode == null || basecode.isBlank()) {
            throw new dev.yapi.domain.common.ValidationException("basecode 不能为空");
        }
        return ResponseEntity.ok(avatarRepository.upsert(uid, basecode, type));
    }

    @GetMapping("/{id}/avatar")
    public ResponseEntity<Avatar> getAvatar(@PathVariable("id") long id) {
        return ResponseEntity.of(avatarRepository.findByUid(id));
    }

    private void requireAdmin() {
        if (!"admin".equalsIgnoreCase(CurrentUser.get() == null ? null : CurrentUser.get().role())) {
            throw new PermissionDeniedException("仅管理员可访问");
        }
    }
}
