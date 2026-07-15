package dev.yapi.domain.follow;

import java.util.List;
import java.util.Optional;

public interface FollowRepository {
    Optional<Follow> findByUidAndProject(long uid, long projectid);
    List<Follow> findByUid(long uid);
    Follow save(Follow follow);
    void delete(long uid, long projectid);
    boolean exists(long uid, long projectid);
}
