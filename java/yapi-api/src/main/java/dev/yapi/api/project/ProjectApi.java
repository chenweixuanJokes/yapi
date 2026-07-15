package dev.yapi.api.project;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public final class ProjectApi {
    private ProjectApi() {}
    @Schema(name = "ProjectRequest")
    public record ProjectRequest(
        @NotBlank String name,
        String basepath,
        @JsonAlias("desc") String description,
        @JsonProperty @JsonAlias("group_id") Long groupId,
        @JsonAlias("project_type") String projectType,
        String icon,
        String color
    ) {}
    @Schema(name = "ProjectResponse")
    public record ProjectResponse(
        Long id,
        String name,
        String basepath,
        String description,
        Long groupId,
        String projectType,
        String icon,
        String color,
        Long uid,
        Long addTime,
        Long upTime,
        JsonNode env,
        JsonNode tag,
        Boolean isMockOpen,
        Boolean strice,
        Boolean switchNotice,
        java.util.List<dev.yapi.api.interface_.InterfaceCatApi.InterfaceCatResponse> cat,
        String role
    ) {}
    @Schema(name = "ProjectUpdateRequest")
    public record ProjectUpdateRequest(
        String name,
        @JsonAlias("desc") String description,
        String basepath,
        String icon,
        String color,
        @JsonAlias("switch_notice") Boolean switchNotice
    ) {}
    @Schema(name = "EnvEntry")
    public record EnvEntry(String name, String domain, JsonNode header, JsonNode global) {}
    @Schema(name = "EnvSaveRequest")
    public record EnvSaveRequest(java.util.List<EnvEntry> env) {}
    @Schema(name = "ProjectMemberRequest")
    public record ProjectMemberRequest(
        @JsonAlias("member_uids") java.util.List<Long> memberUids,
        String role
    ) {}
}
