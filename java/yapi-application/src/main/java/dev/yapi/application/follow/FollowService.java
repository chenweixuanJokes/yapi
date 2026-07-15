package dev.yapi.application.follow;

import dev.yapi.domain.common.NotFoundException;
import dev.yapi.domain.follow.Follow;
import dev.yapi.domain.follow.FollowRepository;
import dev.yapi.domain.project.Project;
import dev.yapi.domain.project.ProjectRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class FollowService {

    private final FollowRepository followRepo;
    private final ProjectRepository projectRepo;

    public FollowService(FollowRepository followRepo, ProjectRepository projectRepo) {
        this.followRepo = followRepo;
        this.projectRepo = projectRepo;
    }

    @Transactional
    public Follow follow(long uid, long projectid) {
        Project p = projectRepo.findById(projectid).orElseThrow(() -> new NotFoundException("项目不存在"));
        return followRepo.save(new Follow(null, uid, projectid, p.name(), p.icon(), p.color()));
    }

    @Transactional
    public void unfollow(long uid, long projectid) {
        followRepo.delete(uid, projectid);
    }

    public List<Follow> list(long uid) {
        return followRepo.findByUid(uid);
    }

    public boolean isFollowing(long uid, long projectid) {
        return followRepo.exists(uid, projectid);
    }
}
