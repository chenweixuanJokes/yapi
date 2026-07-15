package dev.yapi.domain.collection;

import com.fasterxml.jackson.databind.JsonNode;

import java.time.Instant;

/** 接口用例。 */
public record InterfaceCase(
    Long id,
    String casename,
    Long uid,
    Long colId,
    Integer index,
    Long projectId,
    Long interfaceId,
    String caseEnv,
    JsonNode reqParams,
    JsonNode reqHeaders,
    JsonNode reqQuery,
    JsonNode reqBodyForm,
    String reqBodyOther,
    String testResBody,
    String testStatus,
    JsonNode testResHeader,
    Boolean mockVerify,
    Boolean enableScript,
    String testScript,
    Instant addTime,
    Instant upTime
) {}
