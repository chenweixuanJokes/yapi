package dev.yapi.domain.interface_;

import com.fasterxml.jackson.databind.JsonNode;

import java.time.Instant;

/**
 * 接口实体。对应原 Mongoose interface schema。
 */
public record Interface(
    Long id,
    String title,
    Long uid,
    String path,
    String method,
    Long projectId,
    Long catid,
    Long editUid,
    String status,    // undone / done
    String desc,
    String markdown,
    String type,      // static / var
    JsonNode queryPath,
    JsonNode reqQuery,
    JsonNode reqHeaders,
    JsonNode reqParams,
    String reqBodyType,
    Boolean reqBodyIsJsonSchema,
    JsonNode reqBodyForm,
    String reqBodyOther,
    String resBodyType,
    String resBody,
    Boolean resBodyIsJsonSchema,
    String customFieldValue,
    Boolean apiOpened,
    Integer index,
    JsonNode tag,
    Instant addTime,
    Instant upTime
) {}
