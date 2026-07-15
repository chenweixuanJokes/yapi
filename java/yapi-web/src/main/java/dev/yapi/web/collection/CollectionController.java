package dev.yapi.web.collection;

import dev.yapi.api.collection.CollectionApi.CaseRequest;
import dev.yapi.api.collection.CollectionApi.CaseResponse;
import dev.yapi.api.collection.CollectionApi.CollectionRequest;
import dev.yapi.api.collection.CollectionApi.CollectionResponse;
import dev.yapi.application.auth.CurrentUser;
import dev.yapi.application.collection.CollectionService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Collection", description = "测试集合与用例")
@RestController
@RequestMapping("/api/v1")
public class CollectionController {

    private final CollectionService service;

    public CollectionController(CollectionService service) {
        this.service = service;
    }

    @GetMapping("/collections")
    public List<CollectionResponse> listCols(@RequestParam("projectId") long projectId) {
        return service.listCols(projectId);
    }

    @GetMapping("/collections/{id}")
    public CollectionResponse getCol(@PathVariable long id) { return service.getCol(id); }

    @PostMapping("/collections")
    public CollectionResponse createCol(@Valid @RequestBody CollectionRequest req) {
        return service.createCol(CurrentUser.requireUid(), req);
    }

    @DeleteMapping("/collections/{id}")
    public ResponseEntity<Void> deleteCol(@PathVariable long id) {
        service.deleteCol(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/collections/{cid}/cases")
    public List<CaseResponse> listCases(@PathVariable long cid) { return service.listCases(cid); }

    @GetMapping("/cases/{id}")
    public CaseResponse getCase(@PathVariable long id) { return service.getCase(id); }

    @PostMapping("/cases")
    public CaseResponse createCase(@Valid @RequestBody CaseRequest req) {
        return service.createCase(CurrentUser.requireUid(), req);
    }

    @DeleteMapping("/cases/{id}")
    public ResponseEntity<Void> deleteCase(@PathVariable long id) {
        service.deleteCase(id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/cases/{id}/index")
    public ResponseEntity<Void> updateCaseIndex(@PathVariable long id, @RequestParam int index) {
        service.updateCaseIndex(id, index);
        return ResponseEntity.noContent().build();
    }
}
