package dev.yapi.domain.project;

import com.fasterxml.jackson.databind.JsonNode;

import java.time.Instant;
import java.util.List;

/**
 * 项目实体。对应原 Mongoose project schema。
 */
public record Project(
    Long id,
    Long uid,
    String name,
    String basepath,
    Boolean switchNotice,
    String description,
    Long groupId,
    String projectType,    // public / private
    List<Member> members,
    JsonNode env,
    String icon,
    String color,
    String preScript,
    String afterScript,
    String projectMockScript,
    Boolean isMockOpen,
    Boolean strice,
    Boolean isJson5,
    JsonNode tag,
    Instant addTime,
    Instant upTime
) {
    public record Member(long uid, String role, String username, String email, Boolean emailNotice) {}
}
