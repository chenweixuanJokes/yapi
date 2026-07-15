package dev.yapi.application.search;

import dev.yapi.domain.group.GroupRepository;
import dev.yapi.domain.interface_.InterfaceRepository;
import dev.yapi.domain.project.ProjectRepository;
import dev.yapi.domain.user.User;
import dev.yapi.domain.user.UserRepository;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 跨域聚合搜索：项目 / 分组 / 接口 / 用户。各 Repository 已有 searchByKeyword。 */
@Service
public class SearchService {

    private final ProjectRepository projectRepo;
    private final GroupRepository groupRepo;
    private final InterfaceRepository interfaceRepo;
    private final UserRepository userRepo;

    public SearchService(ProjectRepository projectRepo, GroupRepository groupRepo,
                         InterfaceRepository interfaceRepo, UserRepository userRepo) {
        this.projectRepo = projectRepo;
        this.groupRepo = groupRepo;
        this.interfaceRepo = interfaceRepo;
        this.userRepo = userRepo;
    }

    public Map<String, Object> search(String q) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("project", projectRepo.searchByKeyword(q));
        m.put("group", groupRepo.searchByKeyword(q));
        m.put("interface", interfaceRepo.searchByKeyword(q));
        return m;
    }

    public List<User> searchUsers(String q) {
        return userRepo.searchByKeyword(q);
    }
}
