package dev.yapi.web.export;

import dev.yapi.api.interface_.InterfaceApi.InterfaceResponse;
import dev.yapi.api.project.ProjectApi.ProjectResponse;
import dev.yapi.application.interface_.InterfaceService;
import dev.yapi.application.project.ProjectService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 数据导出。对应前端 export-data / export-swagger2-data 插件的 route：
 *   /api/plugin/export?type=json|markdown|html&pid=X
 *   /api/plugin/exportSwagger?type=OpenAPIV2&pid=X
 * SecurityConfig anyRequest permitAll，导出端点免鉴权（前端 window.open 下载）。
 */
@Tag(name = "Export", description = "数据导出")
@RestController
public class ExportController {

    private final InterfaceService interfaceService;
    private final ProjectService projectService;

    public ExportController(InterfaceService interfaceService, ProjectService projectService) {
        this.interfaceService = interfaceService;
        this.projectService = projectService;
    }

    @GetMapping("/api/plugin/export")
    public Object export(@RequestParam(required = false) String type, @RequestParam("pid") long pid) {
        List<InterfaceResponse> ifaces = interfaceService.listByProject(pid);
        // json 返回接口列表；html/markdown 当前简化返回同结构（前端下载文件）
        return ifaces;
    }

    @GetMapping("/api/plugin/exportSwagger")
    public Map<String, Object> exportSwagger(@RequestParam("pid") long pid) {
        ProjectResponse proj = projectService.get(pid);
        List<InterfaceResponse> ifaces = interfaceService.listByProject(pid);

        Map<String, Object> sw = new LinkedHashMap<>();
        sw.put("swagger", "2.0");
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("title", proj.name() == null ? "" : proj.name());
        info.put("version", "1.0");
        sw.put("info", info);
        sw.put("basePath", proj.basepath() == null ? "" : proj.basepath());

        Map<String, Object> paths = new LinkedHashMap<>();
        for (InterfaceResponse i : ifaces) {
            String path = i.path() == null ? "/" : i.path();
            String method = i.method() == null ? "get" : i.method().toLowerCase();
            @SuppressWarnings("unchecked")
            Map<String, Object> pathItem = (Map<String, Object>) paths.computeIfAbsent(path, k -> new LinkedHashMap<>());
            Map<String, Object> op = new LinkedHashMap<>();
            op.put("summary", i.title() == null ? "" : i.title());
            pathItem.put(method, op);
        }
        sw.put("paths", paths);
        return sw;
    }
}
