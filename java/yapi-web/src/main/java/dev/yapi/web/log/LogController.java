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
}
