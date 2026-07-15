package dev.yapi.domain.group;

import com.fasterxml.jackson.databind.JsonNode;
import dev.yapi.api.group.GroupApi.MemberEntry;

import java.time.Instant;
import java.util.List;

/**
 * 分组实体。对应原 Mongoose group schema。
 */
public record Group(
    Long id,
    Long uid,
    String groupName,
    String groupDesc,
    String type,           // public / private
    List<MemberEntry> members,
    JsonNode customField1,
    Instant addTime,
    Instant upTime
) {
    /** 内部成员角色便捷封装。 */
    public record Member(long uid, String role, String username, String email) {
        public MemberEntry toEntry() { return new MemberEntry(uid, role, username, email); }
    }
}
