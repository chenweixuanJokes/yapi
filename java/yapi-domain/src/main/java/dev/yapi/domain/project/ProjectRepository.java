package dev.yapi.domain.project;

import java.util.List;
import java.util.Optional;

public interface ProjectRepository {

    Optional<Project> findById(long id);

    List<Project> findByGroupId(long groupId);

    List<Project> searchByKeyword(String keyword);

    Project save(Project project);

    void update(Project project);

    /** 仅更新项目的 env（环境配置）字段。 */
    void updateEnv(long projectId, com.fasterxml.jackson.databind.JsonNode env);

    void delete(long id);

    void deleteByGroupId(long groupId);

    boolean existsByNameInGroup(String name, long groupId);

    void addMember(long projectId, Project.Member member);

    void removeMember(long projectId, long uid);

    void changeMemberRole(long projectId, long uid, String role);

    boolean hasMember(long projectId, long uid);
}
