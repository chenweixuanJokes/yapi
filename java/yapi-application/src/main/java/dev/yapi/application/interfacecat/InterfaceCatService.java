package dev.yapi.application.interfacecat;

import dev.yapi.api.interface_.InterfaceCatApi.InterfaceCatRequest;
import dev.yapi.api.interface_.InterfaceCatApi.InterfaceCatResponse;
import dev.yapi.application.interface_.InterfaceService;
import dev.yapi.domain.common.NotFoundException;
import dev.yapi.domain.interfacecat.InterfaceCat;
import dev.yapi.domain.interfacecat.InterfaceCatRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class InterfaceCatService {

    private final InterfaceCatRepository repo;
    private final InterfaceService interfaceService;

    public InterfaceCatService(InterfaceCatRepository repo, InterfaceService interfaceService) {
        this.repo = repo;
        this.interfaceService = interfaceService;
    }

    @Transactional
    public InterfaceCatResponse create(long projectId, long uid, InterfaceCatRequest req) {
        InterfaceCat saved = repo.save(new InterfaceCat(
            null, req.name(), uid, projectId, req.desc(), 0, Instant.now(), Instant.now()
        ));
        return toResponse(saved);
    }

    public InterfaceCatResponse get(long id) {
        return toResponse(repo.findById(id).orElseThrow(() -> new NotFoundException("分类不存在: " + id)));
    }

    public List<InterfaceCatResponse> listByProject(long projectId) {
        return repo.findByProjectId(projectId).stream().map(InterfaceCatService::toResponse).toList();
    }

    /**
     * list_menu：分类树（每分类含其下接口列表），供前端接口页左侧菜单。
     *
     * <p>对应原 Node {@code /api/interface/list_menu}，前端 InterfaceMenu.getList 依赖此结构：
     * {@code [{id, name, desc, list:[接口]}, ...]}。
     */
    public List<Map<String, Object>> menu(long projectId) {
        return repo.findByProjectId(projectId).stream().map(cat -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", cat.id());
            m.put("name", cat.name());
            m.put("desc", cat.desc());
            m.put("uid", cat.uid());
            m.put("projectId", cat.projectId());
            m.put("list", interfaceService.listByCat(cat.id()));
            return m;
        }).toList();
    }

    @Transactional
    public InterfaceCatResponse update(long id, InterfaceCatRequest req) {
        InterfaceCat cat = repo.findById(id).orElseThrow(() -> new NotFoundException("分类不存在"));
        InterfaceCat updated = new InterfaceCat(
            cat.id(), req.name() != null ? req.name() : cat.name(),
            cat.uid(), cat.projectId(), req.desc(), cat.index(),
            cat.addTime(), Instant.now()
        );
        repo.update(updated);
        return toResponse(updated);
    }

    @Transactional
    public void delete(long id) { repo.delete(id); }

    public static InterfaceCatResponse toResponse(InterfaceCat cat) {
        return new InterfaceCatResponse(cat.id(), cat.name(), cat.projectId(), cat.uid(), cat.desc(), cat.index());
    }
}
