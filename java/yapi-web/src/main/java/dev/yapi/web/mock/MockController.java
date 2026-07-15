package dev.yapi.web.mock;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.yapi.application.mock.MockService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * Mock 路由控制器。匹配 {@code /mock/{projectId}/**} 下所有方法。
 *
 * <p>对应原 {@code server/middleware/mockServer.js} 的入口。
 */
@Tag(name = "Mock", description = "项目级 Mock 服务")
@RestController
public class MockController {

    private final MockService mockService;
    private final ObjectMapper om = new ObjectMapper();

    public MockController(MockService mockService) {
        this.mockService = mockService;
    }

    @RequestMapping("/mock/{projectId}/**")
    public ResponseEntity<String> mock(
        @PathVariable long projectId,
        HttpServletRequest request
    ) throws Exception {
        String method = request.getMethod();
        String fullPath = request.getRequestURI().substring(("/mock/" + projectId).length());
        if (fullPath.isEmpty()) fullPath = "/";

        Map<String, Object> queryMap = new HashMap<>();
        request.getParameterMap().forEach((k, v) -> queryMap.put(k, v.length == 1 ? v[0] : v));
        JsonNode query = om.valueToTree(queryMap);

        JsonNode body = null;
        String ct = request.getContentType();
        if (ct != null && (ct.contains("application/json") || ct.contains("text/plain"))) {
            String bodyStr = new String(request.getInputStream().readAllBytes());
            if (!bodyStr.isBlank()) {
                try { body = om.readTree(bodyStr); } catch (Exception ignored) { body = om.valueToTree(bodyStr); }
            }
        }

        JsonNode result = mockService.mock(projectId, fullPath, method, query, body);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(om.writeValueAsString(result));
    }
}

