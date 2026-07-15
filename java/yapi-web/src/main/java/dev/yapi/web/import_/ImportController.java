package dev.yapi.web.import_;

import dev.yapi.domain.common.ValidationException;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

/**
 * 数据导入：服务端代理拉取远程 swagger/openapi JSON（绕过浏览器 CORS）。
 * 文件解析在前端完成（FileReader + 导入插件），批量建接口复用 POST /api/v1/interfaces。
 */
@Tag(name = "Import", description = "数据导入")
@RestController
@RequestMapping("/api/v1/projects/{id}/import")
public class ImportController {

    private static final HttpClient HTTP = HttpClient.newHttpClient();

    @GetMapping("/swagger")
    public ResponseEntity<String> swagger(@PathVariable long id, @RequestParam String url) {
        try {
            HttpResponse<String> resp = HTTP.send(
                HttpRequest.newBuilder(URI.create(url)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
            return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(resp.body());
        } catch (Exception e) {
            throw new ValidationException("拉取 swagger 失败: " + e.getMessage());
        }
    }
}
