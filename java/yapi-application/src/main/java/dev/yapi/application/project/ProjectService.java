package dev.yapi.application.project;

import dev.yapi.api.project.ProjectApi.ProjectRequest;
import dev.yapi.api.project.ProjectApi.ProjectResponse;
import dev.yapi.api.project.ProjectApi.ProjectUpdateRequest;
import dev.yapi.application.auth.CurrentUser;
import dev.yapi.application.interfacecat.InterfaceCatService;
import dev.yapi.domain.common.AlreadyExistsException;
import dev.yapi.domain.common.NotFoundException;
import dev.yapi.domain.common.PermissionDeniedException;
import dev.yapi.domain.interfacecat.InterfaceCatRepository;
import dev.yapi.domain.project.Project;
import dev.yapi.domain.project.ProjectRepository;
import dev.yapi.domain.user.User;
import dev.yapi.domain.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final InterfaceCatRepository catRepository;

    public ProjectService(ProjectRepository projectRepository, UserRepository userRepository, InterfaceCatRepository catRepository) {
        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
        this.catRepository = catRepository;
    }

    @Transactional
    public ProjectResponse create(long uid, ProjectRequest req) {
        if (req.groupId() == null) {
            throw new dev.yapi.domain.common.ValidationException("groupId 必填");
        }
        if (projectRepository.existsByNameInGroup(req.name(), req.groupId())) {
            throw new AlreadyExistsException("项目名在分组内已存在：" + req.name());
        }
        User creator = userRepository.findById(uid)
            .orElseThrow(() -> new NotFoundException("用户不存在"));
        long now = Instant.now().getEpochSecond();
        List<Project.Member> members = List.of(new Project.Member(uid, "owner", creator.username(), creator.email(), true));
        Project p = new Project(
            null, uid, req.name(), req.basepath(), true, req.description(),
            req.groupId(),
            req.projectType() == null ? "private" : req.projectType(),
            members, null, req.icon(), req.color(),
            null, null, null, false, false, true,
            null, Instant.ofEpochSecond(now), Instant.ofEpochSecond(now)
        );
        return toResponse(projectRepository.save(p));
    }

    public ProjectResponse get(long id) {
        return toResponse(projectRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("项目不存在: " + id)));
    }

    public List<ProjectResponse> listByGroup(long groupId) {
        return projectRepository.findByGroupId(groupId).stream().map(this::toResponse).toList();
    }

    @Transactional
    public ProjectResponse update(long id, ProjectUpdateRequest req) {
        Project p = projectRepository.findById(id).orElseThrow(() -> new NotFoundException("项目不存在"));
        Project updated = new Project(
            p.id(), p.uid(),
            req.name() != null ? req.name() : p.name(),
            req.basepath() != null ? req.basepath() : p.basepath(),
            req.switchNotice() != null ? req.switchNotice() : p.switchNotice(),
            req.description() != null ? req.description() : p.description(),
            p.groupId(), p.projectType(), p.members(), p.env(),
            req.icon() != null ? req.icon() : p.icon(),
            req.color() != null ? req.color() : p.color(),
            p.preScript(), p.afterScript(), p.projectMockScript(),
            p.isMockOpen(), p.strice(), p.isJson5(), p.tag(),
            p.addTime(), Instant.now()
        );
        projectRepository.update(updated);
        return toResponse(updated);
    }

    @Transactional
    public void saveEnv(long projectId, java.util.List<dev.yapi.api.project.ProjectApi.EnvEntry> env) {
        projectRepository.findById(projectId).orElseThrow(() -> new NotFoundException("项目不存在"));
        com.fasterxml.jackson.databind.JsonNode node = env == null ? null
            : new com.fasterxml.jackson.databind.ObjectMapper().valueToTree(env);
        projectRepository.updateEnv(projectId, node);
    }

    public com.fasterxml.jackson.databind.JsonNode getEnv(long projectId) {
        return projectRepository.findById(projectId).map(Project::env).orElse(null);
    }

    @Transactional
    public void delete(long id) {
        projectRepository.delete(id);
    }

    // ===== 项目成员管理（对应原 /api/project/{get_member_list,add_member,del_member,change_member_role}）=====

    public List<Project.Member> getMembers(long id) {
        Project p = projectRepository.findById(id).orElseThrow(() -> new NotFoundException("项目不存在: " + id));
        return p.members() == null ? List.of() : p.members();
    }

    /** 批量添加成员，返回 {add_members, exist_members}（前端按此提示新增/已存在）。 */
    @Transactional
    public Map<String, Object> addMembers(long projectId, long operatorUid, List<Long> memberUids, String role) {
        Project p = projectRepository.findById(projectId).orElseThrow(() -> new NotFoundException("项目不存在"));
        requireProjectOwner(p, operatorUid);
        String safeRole = role == null ? "dev" : role;
        List<Project.Member> add = new ArrayList<>();
        List<Project.Member> exist = new ArrayList<>();
        if (memberUids == null) {
            return Map.of("add_members", add, "exist_members", exist);
        }
        for (long mUid : memberUids) {
            if (projectRepository.hasMember(projectId, mUid)) {
                if (p.members() != null) {
                    p.members().stream().filter(m -> m.uid() == mUid).findFirst().ifPresent(exist::add);
                }
            } else {
                User u = userRepository.findById(mUid).orElseThrow(() -> new NotFoundException("用户不存在: " + mUid));
                Project.Member m = new Project.Member(mUid, safeRole, u.username(), u.email(), false);
                projectRepository.addMember(projectId, m);
                add.add(m);
            }
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("add_members", add);
        out.put("exist_members", exist);
        return out;
    }

    @Transactional
    public void removeMember(long projectId, long operatorUid, long memberUid) {
        Project p = projectRepository.findById(projectId).orElseThrow(() -> new NotFoundException("项目不存在"));
        requireProjectOwner(p, operatorUid);
        projectRepository.removeMember(projectId, memberUid);
    }

    @Transactional
    public void changeMemberRole(long projectId, long operatorUid, long memberUid, String role) {
        Project p = projectRepository.findById(projectId).orElseThrow(() -> new NotFoundException("项目不存在"));
        requireProjectOwner(p, operatorUid);
        projectRepository.changeMemberRole(projectId, memberUid, role);
    }

    private void requireProjectOwner(Project p, long uid) {
        boolean isOwner = p.uid() != null && p.uid() == uid
            || p.members() != null && p.members().stream().anyMatch(m -> m.uid() == uid && "owner".equals(m.role()));
        if (!isOwner) {
            throw new PermissionDeniedException("需要 owner 权限");
        }
    }

    public void requireMember(long projectId, long uid) {
        if (!projectRepository.hasMember(projectId, uid)) {
            throw new dev.yapi.domain.common.PermissionDeniedException("不是项目成员");
        }
    }

    public boolean checkName(String name, long groupId) {
        return projectRepository.existsByNameInGroup(name, groupId);
    }

    public ProjectResponse toResponse(Project p) {
        long uid = 0;
        String userRole = null;
        CurrentUser.Holder h = CurrentUser.get();
        if (h != null) {
            uid = h.uid();
            userRole = h.role();
        }
        return new ProjectResponse(
            p.id(), p.name(), p.basepath(), p.description(), p.groupId(), p.projectType(),
            p.icon(), p.color(), p.uid(),
            p.addTime() == null ? null : p.addTime().getEpochSecond(),
            p.upTime() == null ? null : p.upTime().getEpochSecond(),
            p.env(), p.tag(), p.isMockOpen(), p.strice(), p.switchNotice(),
            catRepository.findByProjectId(p.id()).stream().map(InterfaceCatService::toResponse).toList(),
            roleOf(p, uid, userRole)
        );
    }

    /** 当前请求用户在该项目的角色（owner/dev/guest/admin），供前端项目权限判断。 */
    private static String roleOf(Project p, long uid, String userRole) {
        if ("admin".equals(userRole)) {
            return "admin";
        }
        if (p.members() != null) {
            for (Project.Member m : p.members()) {
                if (m.uid() == uid) {
                    return m.role() == null ? "member" : m.role();
                }
            }
        }
        if (p.uid() != null && p.uid() == uid) {
            return "owner";
        }
        return "guest";
    }
}
