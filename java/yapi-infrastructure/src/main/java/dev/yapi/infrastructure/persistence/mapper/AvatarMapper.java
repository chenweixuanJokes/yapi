package dev.yapi.infrastructure.persistence.mapper;

import dev.yapi.infrastructure.persistence.entity.AvatarPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface AvatarMapper {

    AvatarPO findByUid(@Param("uid") long uid);

    int upsert(AvatarPO avatar);
}
