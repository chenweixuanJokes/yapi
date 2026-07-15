package dev.yapi.domain.group;

import java.util.List;
import java.util.Optional;

public interface GroupRepository {

    Optional<Group> findById(long id);

    List<Group> listPublic();

    List<Group> searchByKeyword(String keyword);

    Group save(Group group);

    void update(Group group);

    void delete(long id);

    boolean existsByGroupName(String name);

    void addMember(long groupId, Group.Member member);

    void removeMember(long groupId, long uid);

    void changeMemberRole(long groupId, long uid, String role);

    boolean hasMember(long groupId, long uid);

    long countPublic();
}
