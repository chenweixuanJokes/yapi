package dev.yapi.domain.collection;

import com.fasterxml.jackson.databind.JsonNode;

import java.time.Instant;

/** 接口集合（测试集合）。 */
public record InterfaceCol(
    Long id,
    String name,
    Long uid,
    Long projectId,
    String desc,
    Integer index,
    String testReport,
    Boolean checkHttpCodeIs200,
    Boolean checkResponseSchema,
    JsonNode checkResponseField,
    JsonNode checkScript,
    Instant addTime,
    Instant upTime
) {}
