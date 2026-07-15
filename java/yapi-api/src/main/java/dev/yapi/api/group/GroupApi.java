package dev.yapi.api.group;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public final class GroupApi {

    private GroupApi() {}

    @Schema(name = "GroupRequest")
    public record GroupRequest(
        @NotBlank @JsonAlias("group_name") String groupName,
        @JsonAlias("group_desc") String groupDesc,
        String type
    ) {}

    @Schema(name = "GroupResponse")
    public record GroupResponse(
        Long id,
        String groupName,
        String groupDesc,
        String type,
        Long uid,
        Long addTime,
        Long upTime,
        java.util.List<MemberEntry> members,
        com.fasterxml.jackson.databind.JsonNode customField1,
        String role
    ) {}

    @Schema(name = "MemberEntry")
    public record MemberEntry(
        long uid,
        String role,
        String username,
        String email
    ) {}

    @Schema(name = "MemberRequest")
    public record MemberRequest(
        @JsonProperty long uid,
        @JsonProperty String role
    ) {}

    @Schema(name = "ChangeRoleRequest")
    public record ChangeRoleRequest(@NotBlank String role) {}
}
