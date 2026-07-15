package dev.yapi.web.group;

import dev.yapi.api.group.GroupApi;
import dev.yapi.api.group.GroupApi.ChangeRoleRequest;
import dev.yapi.api.group.GroupApi.GroupRequest;
import dev.yapi.api.group.GroupApi.GroupResponse;
import dev.yapi.api.group.GroupApi.MemberRequest;
import dev.yapi.application.auth.CurrentUser;
import dev.yapi.application.group.GroupService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Group", description = "分组管理")
@RestController
@RequestMapping("/api/v1/groups")
public class GroupController {

    private final GroupService groupService;

    public GroupController(GroupService groupService) {
        this.groupService = groupService;
    }

    @GetMapping
    public List<GroupResponse> list() {
        return groupService.list();
    }

    @GetMapping("/{id}")
    public GroupResponse get(@PathVariable long id) {
        return groupService.get(id);
    }

    /** 分组成员列表（对应原 /api/group/get_member_list）。 */
    @GetMapping("/{id}/members")
    public java.util.List<GroupApi.MemberEntry> listMembers(@PathVariable long id) {
        return groupService.listMembers(id);
    }

    @PostMapping
    public GroupResponse create(@Valid @RequestBody GroupRequest req) {
        return groupService.create(CurrentUser.requireUid(), req);
    }

    @PutMapping("/{id}")
    public GroupResponse update(@PathVariable long id, @Valid @RequestBody GroupRequest req) {
        return groupService.update(id, CurrentUser.requireUid(), req);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable long id) {
        groupService.delete(id, CurrentUser.requireUid());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/members")
    public GroupResponse addMember(@PathVariable long id, @RequestBody MemberRequest req) {
        return groupService.addMember(id, CurrentUser.requireUid(), req.uid(), req.role() == null ? "dev" : req.role());
    }

    @DeleteMapping("/{id}/members/{uid}")
    public GroupResponse removeMember(@PathVariable long id, @PathVariable long uid) {
        return groupService.removeMember(id, CurrentUser.requireUid(), uid);
    }

    @PutMapping("/{id}/members/{uid}/role")
    public GroupResponse changeMemberRole(@PathVariable long id, @PathVariable long uid, @RequestBody @Valid ChangeRoleRequest req) {
        return groupService.changeMemberRole(id, CurrentUser.requireUid(), uid, req.role());
    }
}
