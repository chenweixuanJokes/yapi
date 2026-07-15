package dev.yapi.web.interface_;

import dev.yapi.api.interface_.InterfaceCatApi.InterfaceCatRequest;
import dev.yapi.api.interface_.InterfaceCatApi.InterfaceCatResponse;
import dev.yapi.application.auth.CurrentUser;
import dev.yapi.application.interfacecat.InterfaceCatService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "InterfaceCategory", description = "接口分类")
@RestController
@RequestMapping("/api/v1/projects/{pid}/categories")
public class InterfaceCatController {

    private final InterfaceCatService service;

    public InterfaceCatController(InterfaceCatService service) { this.service = service; }

    @GetMapping
    public List<InterfaceCatResponse> list(@PathVariable long pid) {
        return service.listByProject(pid);
    }

    /** list_menu：分类树 + 每分类下的接口列表（供前端接口页左侧菜单）。 */
    @GetMapping("/menu")
    public List<java.util.Map<String, Object>> menu(@PathVariable long pid) {
        return service.menu(pid);
    }

    @PostMapping
    public InterfaceCatResponse create(@PathVariable long pid, @Valid @RequestBody InterfaceCatRequest req) {
        return service.create(pid, CurrentUser.requireUid(), req);
    }

    @GetMapping("/{id}")
    public InterfaceCatResponse get(@PathVariable long pid, @PathVariable long id) {
        return service.get(id);
    }

    @PutMapping("/{id}")
    public InterfaceCatResponse update(@PathVariable long pid, @PathVariable long id, @RequestBody InterfaceCatRequest req) {
        return service.update(id, req);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable long pid, @PathVariable long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
