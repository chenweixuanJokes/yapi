package dev.yapi.web.interface_;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.yapi.api.interface_.InterfaceApi.InterfaceRequest;
import dev.yapi.api.interface_.InterfaceApi.InterfaceResponse;
import dev.yapi.application.auth.CurrentUser;
import dev.yapi.application.interface_.InterfaceService;
import dev.yapi.domain.mock.engine.JsonSchemaFaker;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(name = "Interface", description = "接口管理")
@RestController
@RequestMapping("/api/v1/interfaces")
public class InterfaceController {

    private final InterfaceService service;

    public InterfaceController(InterfaceService service) {
        this.service = service;
    }

    @GetMapping
    public List<InterfaceResponse> list(
        @RequestParam(value = "projectId", required = false) Long projectId,
        @RequestParam(value = "catId", required = false) Long catId
    ) {
        if (catId != null) return service.listByCat(catId);
        if (projectId != null) return service.listByProject(projectId);
        return List.of();
    }

    @GetMapping("/{id}")
    public InterfaceResponse get(@PathVariable long id) {
        return service.get(id);
    }

    @PostMapping
    public InterfaceResponse create(@Valid @RequestBody InterfaceRequest req) {
        return service.create(CurrentUser.requireUid(), req);
    }

    @PutMapping("/{id}")
    public InterfaceResponse update(@PathVariable long id, @RequestBody InterfaceRequest req) {
        return service.update(id, req);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}/index")
    public ResponseEntity<Void> updateIndex(@PathVariable long id, @RequestParam int index) {
        service.updateIndex(id, index);
        return ResponseEntity.noContent().build();
    }

    /** JSON Schema → JSON（运行页解析 req_body 用）。 */
    @PostMapping("/schema2json")
    public JsonNode schema2json(@RequestBody Map<String, Object> body) {
        ObjectMapper om = new ObjectMapper();
        JsonNode schema = om.valueToTree(body.get("schema"));
        return JsonSchemaFaker.fake(schema);
    }
}
