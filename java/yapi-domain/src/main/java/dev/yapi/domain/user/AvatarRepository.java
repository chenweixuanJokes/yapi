package dev.yapi.domain.user;

import java.util.Optional;

public interface AvatarRepository {
    Optional<Avatar> findByUid(long uid);

    Avatar upsert(long uid, String basecode, String type);
}
