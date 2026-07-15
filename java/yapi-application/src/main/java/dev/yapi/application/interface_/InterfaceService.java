package dev.yapi.application.interface_;

import dev.yapi.api.interface_.InterfaceApi.InterfaceRequest;
import dev.yapi.api.interface_.InterfaceApi.InterfaceResponse;
import dev.yapi.domain.common.NotFoundException;
import dev.yapi.domain.interface_.Interface;
import dev.yapi.domain.interface_.InterfaceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class InterfaceService {

    private final InterfaceRepository repo;

    public InterfaceService(InterfaceRepository repo) { this.repo = repo; }

    @Transactional
    public InterfaceResponse create(long uid, InterfaceRequest req) {
        if (req.projectId() == null || req.catid() == null)
            throw new dev.yapi.domain.common.ValidationException("projectId/catid required");
        long now = Instant.now().getEpochSecond();
        Interface i = new Interface(null, req.title(), uid, req.path(), req.method(),
            req.projectId(), req.catid(), 0L, req.status(), req.desc(), null,
            req.type() == null ? "static" : req.type(),
            req.queryPath(), req.reqQuery(), req.reqHeaders(), req.reqParams(),
            req.reqBodyType(), req.reqBodyIsJsonSchema(), req.reqBodyForm(), req.reqBodyOther(),
            req.resBodyType(), req.resBody(), req.resBodyIsJsonSchema(),
            null, false, req.index() == null ? 0 : req.index(), req.tag(),
            Instant.ofEpochSecond(now), Instant.ofEpochSecond(now));
        return toResponse(repo.save(i));
    }

    public InterfaceResponse get(long id) {
        return toResponse(repo.findById(id).orElseThrow(() -> new NotFoundException("interface not found: " + id)));
    }

    public List<InterfaceResponse> listByCat(long catid) {
        return repo.findByCatId(catid).stream().map(InterfaceService::toResponse).toList();
    }

    public List<InterfaceResponse> listByProject(long projectId) {
        return repo.findByProjectId(projectId).stream().map(InterfaceService::toResponse).toList();
    }

    @Transactional
    public InterfaceResponse update(long id, InterfaceRequest req) {
        Interface i = repo.findById(id).orElseThrow(() -> new NotFoundException("interface not found"));
        Interface updated = new Interface(i.id(),
            req.title() != null ? req.title() : i.title(), i.uid(),
            req.path() != null ? req.path() : i.path(),
            req.method() != null ? req.method() : i.method(),
            req.projectId() != null ? req.projectId() : i.projectId(),
            req.catid() != null ? req.catid() : i.catid(), i.editUid(),
            req.status() != null ? req.status() : i.status(),
            req.desc() != null ? req.desc() : i.desc(), i.markdown(),
            req.type() != null ? req.type() : i.type(),
            req.queryPath() != null ? req.queryPath() : i.queryPath(),
            req.reqQuery() != null ? req.reqQuery() : i.reqQuery(),
            req.reqHeaders() != null ? req.reqHeaders() : i.reqHeaders(),
            req.reqParams() != null ? req.reqParams() : i.reqParams(),
            req.reqBodyType() != null ? req.reqBodyType() : i.reqBodyType(),
            req.reqBodyIsJsonSchema() != null ? req.reqBodyIsJsonSchema() : i.reqBodyIsJsonSchema(),
            req.reqBodyForm() != null ? req.reqBodyForm() : i.reqBodyForm(),
            req.reqBodyOther() != null ? req.reqBodyOther() : i.reqBodyOther(),
            req.resBodyType() != null ? req.resBodyType() : i.resBodyType(),
            req.resBody() != null ? req.resBody() : i.resBody(),
            req.resBodyIsJsonSchema() != null ? req.resBodyIsJsonSchema() : i.resBodyIsJsonSchema(),
            i.customFieldValue(), i.apiOpened(),
            req.index() != null ? req.index() : i.index(),
            req.tag() != null ? req.tag() : i.tag(),
            i.addTime(), Instant.now());
        repo.update(updated);
        return toResponse(updated);
    }

    @Transactional public void delete(long id) { repo.delete(id); }
    @Transactional public void updateIndex(long id, int idx) { repo.updateIndex(id, idx); }
    @Transactional public void updateEditUid(long id, long eid) { repo.updateEditUid(id, eid); }

    public static InterfaceResponse toResponse(Interface i) {
        return new InterfaceResponse(i.id(), i.title(), i.uid(), i.path(), i.method(),
            i.projectId(), i.catid(), i.editUid(), i.status(), i.desc(),
            i.queryPath(), i.reqQuery(), i.reqHeaders(), i.reqParams(),
            i.reqBodyType(), i.reqBodyIsJsonSchema(), i.reqBodyForm(), i.reqBodyOther(),
            i.resBodyType(), i.resBody(), i.resBodyIsJsonSchema(),
            i.apiOpened(), i.index(), i.tag(),
            i.addTime() == null ? null : i.addTime().getEpochSecond(),
            i.upTime() == null ? null : i.upTime().getEpochSecond());
    }
}
