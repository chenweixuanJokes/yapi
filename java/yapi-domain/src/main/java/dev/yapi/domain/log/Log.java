package dev.yapi.domain.log;

import com.fasterxml.jackson.databind.JsonNode;

import java.time.Instant;

/** 操作日志。 */
public record Log(
    Long id,
    Long uid,
    Long typeid,
    String type,    // user/group/interface/project/other/interface_col
    String content,
    String username,
    JsonNode data,
    Instant addTime
) {}
