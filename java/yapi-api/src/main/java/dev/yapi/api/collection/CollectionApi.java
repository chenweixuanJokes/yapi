package dev.yapi.api.collection;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public final class CollectionApi {
    private CollectionApi() {}
    @Schema(name = "CollectionRequest")
    public record CollectionRequest(@NotBlank String name, String desc, @JsonAlias("project_id") Long projectId) {}
    @Schema(name = "CollectionResponse")
    public record CollectionResponse(
        Long id, String name, String desc, Long projectId, Long uid,
        Integer index, Boolean checkHttpCodeIs200, Boolean checkResponseSchema,
        JsonNode checkResponseField, JsonNode checkScript
    ) {}
    @Schema(name = "CaseRequest")
    public record CaseRequest(
        @NotBlank String casename, @JsonAlias("col_id") Long colId,
        @JsonAlias("project_id") Long projectId, @JsonAlias("interface_id") Long interfaceId,
        @JsonAlias("case_env") String caseEnv, Integer index,
        @JsonAlias("req_params") JsonNode reqParams, @JsonAlias("req_headers") JsonNode reqHeaders,
        @JsonAlias("req_query") JsonNode reqQuery, @JsonAlias("req_body_form") JsonNode reqBodyForm,
        @JsonAlias("req_body_other") String reqBodyOther,
        Boolean mockVerify, Boolean enableScript, @JsonAlias("test_script") String testScript
    ) {}
    @Schema(name = "CaseResponse")
    public record CaseResponse(
        Long id, String casename, Long colId, Long projectId, Long interfaceId,
        Integer index, String caseEnv, JsonNode reqParams, JsonNode reqHeaders,
        JsonNode reqQuery, JsonNode reqBodyForm, String reqBodyOther,
        String testResBody, String testStatus, JsonNode testResHeader,
        Boolean mockVerify, Boolean enableScript, String testScript,
        Long addTime, Long upTime
    ) {}
}
