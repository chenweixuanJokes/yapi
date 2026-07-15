package dev.yapi.application.group;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import dev.yapi.api.common.ErrorCode;
import dev.yapi.api.group.GroupApi.GroupRequest;
import dev.yapi.api.group.GroupApi.GroupResponse;
import dev.yapi.api.group.GroupApi.MemberEntry;
import dev.yapi.application.auth.CurrentUser;
import dev.yapi.domain.common.AlreadyExistsException;
import dev.yapi.domain.common.NotFoundException;
import dev.yapi.domain.common.PermissionDeniedException;
import dev.yapi.domain.group.Group;
import dev.yapi.domain.group.GroupRepository;
import dev.yapi.domain.user.User;
import dev.yapi.domain.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
public class GroupService {

    private final GroupRepository groupRepository;
    private final UserRepository userRepository;

    public GroupService(GroupRepository groupRepository, UserRepository userRepository) {
        this.groupRepository = groupRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public GroupResponse create(long uid, GroupRequest req) {
        if (groupRepository.existsByGroupName(req.groupName())) {
            throw new AlreadyExistsException("分组名已存在：" + req.groupName());
        }
        User creator = userRepository.findById(uid)
            .orElseThrow(() -> new NotFoundException("用户不存在"));
        long now = Instant.now().getEpochSecond();
        List<MemberEntry> members = new ArrayList<>();
        members.add(new MemberEntry(uid, "owner", creator.username(), creator.email()));
        Group saved = groupRepository.save(new Group(
            null,
            uid,
            req.groupName(),
            req.groupDesc(),
            req.type() == null ? "public" : req.type(),
            members,
            null,
            Instant.ofEpochSecond(now),
            Instant.ofEpochSecond(now)
        ));
        return toResponse(saved);
    }

    public GroupResponse get(long id) {
        return toResponse(groupRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("分组不存在: " + id)));
    }

    public List<GroupResponse> list() {
        return groupRepository.listPublic().stream().map(GroupService::toResponse).toList();
    }

    /** 分组成员列表（对应原 /api/group/get_member_list）。 */
    public List<MemberEntry> listMembers(long id) {
        Group g = groupRepository.findById(id).orElseThrow(() -> new NotFoundException("分组不存在: " + id));
        return g.members() == null ? java.util.List.of() : g.members();
    }

    @Transactional
    public GroupResponse update(long id, long uid, GroupRequest req) {
        Group g = groupRepository.findById(id).orElseThrow(() -> new NotFoundException("分组不存在"));
        requireOwner(g, uid);
        Group updated = new Group(g.id(), g.uid(), req.groupName(), req.groupDesc(), g.type(),
            g.members(), g.customField1(), g.addTime(), Instant.now());
        groupRepository.update(updated);
        return toResponse(updated);
    }

    @Transactional
    public void delete(long id, long uid) {
        Group g = groupRepository.findById(id).orElseThrow(() -> new NotFoundException("分组不存在"));
        requireOwner(g, uid);
        groupRepository.delete(id);
    }

    @Transactional
    public GroupResponse addMember(long groupId, long uid, long memberUid, String role) {
        Group g = groupRepository.findById(groupId).orElseThrow(() -> new NotFoundException("分组不存在"));
        requireOwner(g, uid);
        User member = userRepository.findById(memberUid)
            .orElseThrow(() -> new NotFoundException("用户不存在: " + memberUid));
        groupRepository.addMember(groupId, new Group.Member(memberUid, role, member.username(), member.email()));
        return get(groupId);
    }

    @Transactional
    public GroupResponse removeMember(long groupId, long uid, long memberUid) {
        Group g = groupRepository.findById(groupId).orElseThrow(() -> new NotFoundException("分组不存在"));
        requireOwner(g, uid);
        groupRepository.removeMember(groupId, memberUid);
        return get(groupId);
    }

    @Transactional
    public GroupResponse changeMemberRole(long groupId, long uid, long memberUid, String role) {
        Group g = groupRepository.findById(groupId).orElseThrow(() -> new NotFoundException("分组不存在"));
        requireOwner(g, uid);
        groupRepository.changeMemberRole(groupId, memberUid, role);
        return get(groupId);
    }

    public void requireMember(long groupId, long uid) {
        if (!groupRepository.hasMember(groupId, uid)) {
            throw new PermissionDeniedException("不是分组成员");
        }
    }

    public void requireOwner(Group g, long uid) {
        boolean isOwner = g.uid() != null && g.uid() == uid
            || g.members() != null && g.members().stream().anyMatch(m -> m.uid() == uid && "owner".equals(m.role()));
        if (!isOwner) {
            throw new PermissionDeniedException("需要 owner 权限");
        }
    }

    public static GroupResponse toResponse(Group g) {
        return new GroupResponse(
            g.id(),
            g.groupName(),
            g.groupDesc(),
            g.type(),
            g.uid(),
            g.addTime() == null ? null : g.addTime().getEpochSecond(),
            g.upTime() == null ? null : g.upTime().getEpochSecond(),
            g.members(),
            g.customField1() != null ? g.customField1() : JsonNodeFactory.instance.objectNode(),
            roleOf(g)
        );
    }

    /**
     * 计算当前请求用户在该分组的角色（owner/dev/guest/admin）。
     *
     * <p>前端 {@code ProjectList} 用 {@code /(admin)|(owner)|(dev)/.test(role)} 判断"添加项目"按钮是否可用。
     * 系统管理员（CurrentUser.role=admin）在任何分组都返回 admin；否则查分组成员表，
     * 命中返回其成员角色；分组创建者兜底 owner；都不是则 guest。
     */
    private static String roleOf(Group g) {
        long uid = 0;
        String userRole = null;
        CurrentUser.Holder h = CurrentUser.get();
        if (h != null) {
            uid = h.uid();
            userRole = h.role();
        }
        if ("admin".equals(userRole)) {
            return "admin";
        }
        if (g.members() != null) {
            for (MemberEntry m : g.members()) {
                if (m.uid() == uid) {
                    return m.role() == null ? "member" : m.role();
                }
            }
        }
        if (g.uid() != null && g.uid() == uid) {
            return "owner";
        }
        return "guest";
    }
}
