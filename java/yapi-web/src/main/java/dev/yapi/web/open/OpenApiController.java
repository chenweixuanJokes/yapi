package dev.yapi.web.open;

import dev.yapi.api.interface_.InterfaceApi.InterfaceResponse;
import dev.yapi.application.interface_.InterfaceService;
import dev.yapi.application.open.OpenApiService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Open API", description = "项目 token 鉴权的开放接口")
@RestController
@RequestMapping("/api/v1/open")
public class OpenApiController {

    private final OpenApiService openService;
    private final InterfaceService interfaceService;

    public OpenApiController(OpenApiService openService, InterfaceService interfaceService) {
        this.openService = openService;
        this.interfaceService = interfaceService;
    }

    @GetMapping("/projects/{token}/interfaces")
    public List<InterfaceResponse> listInterfaces(@PathVariable String token) {
        long projectId = openService.verifyProjectToken(token);
        return interfaceService.listByProject(projectId);
    }
}
