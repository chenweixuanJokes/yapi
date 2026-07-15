package dev.yapi.web.follow;

import dev.yapi.application.auth.CurrentUser;
import dev.yapi.application.follow.FollowService;
import dev.yapi.domain.follow.Follow;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Follow", description = "关注")
@RestController
@RequestMapping("/api/v1/users/me/follows")
public class FollowController {

    private final FollowService service;

    public FollowController(FollowService service) { this.service = service; }

    @GetMapping
    public List<Follow> list() {
        return service.list(CurrentUser.requireUid());
    }

    @PostMapping("/{projectId}")
    public Follow follow(@PathVariable long projectId) {
        return service.follow(CurrentUser.requireUid(), projectId);
    }

    @DeleteMapping("/{projectId}")
    public ResponseEntity<Void> unfollow(@PathVariable long projectId) {
        service.unfollow(CurrentUser.requireUid(), projectId);
        return ResponseEntity.noContent().build();
    }
}
