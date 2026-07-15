package dev.yapi.api.interface_;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public final class InterfaceCatApi {

    private InterfaceCatApi() {}

    @Schema(name = "InterfaceCatRequest")
    public record InterfaceCatRequest(@NotBlank String name, String desc) {}

    @Schema(name = "InterfaceCatResponse")
    public record InterfaceCatResponse(
        Long id,
        String name,
        Long projectId,
        Long uid,
        String desc,
        Integer index
    ) {}
}
