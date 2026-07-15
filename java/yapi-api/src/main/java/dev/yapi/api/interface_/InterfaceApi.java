package dev.yapi.api.interface_;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public final class InterfaceApi {
    private InterfaceApi() {}
    @Schema(name = "InterfaceRequest")
    public record InterfaceRequest(
        @NotBlank String title, @NotBlank String path, @NotBlank String method,
        Long catid, @JsonAlias("project_id") Long projectId, String status, String desc, String type,
        @JsonAlias("query_path") JsonNode queryPath,
        @JsonAlias("req_query") JsonNode reqQuery,
        @JsonAlias("req_headers") JsonNode reqHeaders,
        @JsonAlias("req_params") JsonNode reqParams,
        @JsonAlias("req_body_type") String reqBodyType,
        @JsonAlias("req_body_is_json_schema") Boolean reqBodyIsJsonSchema,
        @JsonAlias("req_body_form") JsonNode reqBodyForm,
        @JsonAlias("req_body_other") String reqBodyOther,
        @JsonAlias("res_body_type") String resBodyType,
        @JsonAlias("res_body") String resBody,
        @JsonAlias("res_body_is_json_schema") Boolean resBodyIsJsonSchema,
        JsonNode tag, Integer index
    ) {}
    @Schema(name = "InterfaceResponse")
    public record InterfaceResponse(
        Long id, String title, Long uid, String path, String method,
        Long projectId, Long catid, Long editUid, String status, String desc,
        JsonNode queryPath, JsonNode reqQuery, JsonNode reqHeaders, JsonNode reqParams,
        String reqBodyType, Boolean reqBodyIsJsonSchema, JsonNode reqBodyForm, String reqBodyOther,
        String resBodyType, String resBody, Boolean resBodyIsJsonSchema,
        Boolean apiOpened, Integer index, JsonNode tag,
        Long addTime, Long upTime
    ) {}
}
