package dev.yapi.web.log;

import dev.yapi.api.common.PageResponse;
import dev.yapi.application.log.LogService;
import dev.yapi.domain.log.Log;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Log", description = "操作日志")
@RestController
@RequestMapping("/api/v1/logs")
public class LogController {

    private final LogService service;

    public LogController(LogService service) { this.service = service; }

    @GetMapping
    public PageResponse<Log> list(
        @RequestParam("type") String type,
        @RequestParam(value = "typeid", required = false) Long typeidSnake,
        @RequestParam(value = "typeId", required = false) Long typeidCamel,
        @RequestParam(value = "page", defaultValue = "1") int page,
        @RequestParam(value = "size", defaultValue = "20") int size
    ) {
        // 前端发 snake_case typeid，兼容 camel typeId
        long typeid = typeidSnake != null ? typeidSnake : (typeidCamel != null ? typeidCamel : 0L);
        return service.listByType(type, typeid, page, size);
    }

    /** 导入 merge 模式的冲突检查（原 /api/log/list_by_update，POST 带 apis）。
     *  简化返回空（无历史冲突），让批量 add 继续；避免 405/500 中断导入流程。 */
    @PostMapping
    public java.util.List<Log> listByUpdate(@RequestBody(required = false) java.util.Map<String, Object> body) {
        // 前端 HandleImportData 期望数组（u.map），返回空数组表示无冲突
        return java.util.List.of();
    }
}
