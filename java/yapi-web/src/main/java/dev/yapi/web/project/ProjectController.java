package dev.yapi.web.project;

import dev.yapi.api.project.ProjectApi.EnvSaveRequest;
import dev.yapi.api.project.ProjectApi.ProjectMemberRequest;
import dev.yapi.api.project.ProjectApi.ProjectRequest;
import dev.yapi.api.project.ProjectApi.ProjectResponse;
import dev.yapi.api.project.ProjectApi.ProjectUpdateRequest;
import dev.yapi.application.auth.CurrentUser;
import dev.yapi.application.project.ProjectService;
import dev.yapi.domain.project.Project;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(name = "Project", description = "项目管理")
@RestController
@RequestMapping("/api/v1/projects")
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @GetMapping
    public List<ProjectResponse> list(@RequestParam("groupId") long groupId) {
        return projectService.listByGroup(groupId);
    }

    @GetMapping("/check")
    public ResponseEntity<Void> checkName(@RequestParam String name, @RequestParam("group_id") long groupId) {
        return ResponseEntity.status(projectService.checkName(name, groupId) ? 409 : 200).build();
    }

    @GetMapping("/{id}")
    public ProjectResponse get(@PathVariable long id) {
        return projectService.get(id);
    }

    @PostMapping
    public ProjectResponse create(@Valid @RequestBody ProjectRequest req) {
        return projectService.create(CurrentUser.requireUid(), req);
    }

    @PutMapping("/{id}")
    public ProjectResponse update(@PathVariable long id, @RequestBody ProjectUpdateRequest req) {
        return projectService.update(id, req);
    }

    // ===== 环境配置 =====
    @PutMapping("/{id}/env")
    public ResponseEntity<Void> saveEnv(@PathVariable long id, @RequestBody EnvSaveRequest req) {
        projectService.saveEnv(id, req.env());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/env")
    public Map<String, Object> getEnv(@PathVariable long id) {
        Map<String, Object> m = new java.util.HashMap<>();
        m.put("env", projectService.getEnv(id));
        return m;
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable long id) {
        projectService.delete(id);
        return ResponseEntity.noContent().build();
    }

    // ===== 项目成员管理 =====

    @GetMapping("/{id}/members")
    public List<Project.Member> members(@PathVariable long id) {
        return projectService.getMembers(id);
    }

    @PostMapping("/{id}/members")
    public Map<String, Object> addMember(@PathVariable long id, @RequestBody ProjectMemberRequest req) {
        return projectService.addMembers(id, CurrentUser.requireUid(), req.memberUids(), req.role() == null ? "dev" : req.role());
    }

    @DeleteMapping("/{id}/members/{uid}")
    public ResponseEntity<Void> removeMember(@PathVariable long id, @PathVariable long uid) {
        projectService.removeMember(id, CurrentUser.requireUid(), uid);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}/members/{uid}/role")
    public ResponseEntity<Void> changeMemberRole(@PathVariable long id, @PathVariable long uid, @RequestBody ProjectMemberRequest req) {
        projectService.changeMemberRole(id, CurrentUser.requireUid(), uid, req.role());
        return ResponseEntity.noContent().build();
    }
}
