package dev.yapi.web.user;

import dev.yapi.domain.user.Avatar;
import dev.yapi.domain.user.AvatarRepository;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Base64;

/**
 * 兼容老路径 /api/user/avatar?uid=X（原 Node 契约）。
 *
 * <p>前端多处 {@code <img src="/api/user/avatar?uid=X">} 直接用该路径（不经 axios 拦截器，
 * 无法 rewriteUrl）。后端无 handler 时 Spring 把它当静态资源 → NoResourceFoundException（记 ERROR 日志）。
 * 本端点返回二进制图片，让 img 直接渲染；无头像返回 404（前端可 onerror 显示默认头像）。
 */
@RestController
public class LegacyAvatarController {

    private final AvatarRepository avatarRepository;

    public LegacyAvatarController(AvatarRepository avatarRepository) {
        this.avatarRepository = avatarRepository;
    }

    @GetMapping("/api/user/avatar")
    public ResponseEntity<byte[]> avatar(@RequestParam("uid") long uid) {
        return avatarRepository.findByUid(uid)
            .map(a -> {
                byte[] bytes = Base64.getDecoder().decode(a.basecode());
                MediaType type = a.type() != null ? MediaType.parseMediaType(a.type()) : MediaType.IMAGE_PNG;
                return ResponseEntity.ok().contentType(type).body(bytes);
            })
            .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
