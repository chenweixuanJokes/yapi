package dev.yapi.application.collection;

import dev.yapi.api.collection.CollectionApi.CaseRequest;
import dev.yapi.api.collection.CollectionApi.CaseResponse;
import dev.yapi.api.collection.CollectionApi.CollectionRequest;
import dev.yapi.api.collection.CollectionApi.CollectionResponse;
import dev.yapi.domain.collection.CollectionRepository;
import dev.yapi.domain.collection.InterfaceCase;
import dev.yapi.domain.collection.InterfaceCol;
import dev.yapi.domain.common.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class CollectionService {

    private final CollectionRepository repo;

    public CollectionService(CollectionRepository r) { this.repo = r; }

    @Transactional
    public CollectionResponse createCol(long uid, CollectionRequest req) {
        InterfaceCol c = repo.saveCol(new InterfaceCol(null, req.name(), uid, req.projectId(), req.desc(), 0, "{}", false, false, null, null, Instant.now(), Instant.now()));
        return toCol(c);
    }

    public CollectionResponse getCol(long id) {
        return toCol(repo.findColById(id).orElseThrow(() -> new NotFoundException("collection not found")));
    }

    public List<CollectionResponse> listCols(long projectId) {
        return repo.findColByProjectId(projectId).stream().map(CollectionService::toCol).toList();
    }

    @Transactional public void deleteCol(long id) { repo.deleteCol(id); }

    @Transactional
    public CaseResponse createCase(long uid, CaseRequest req) {
        long now = Instant.now().getEpochSecond();
        InterfaceCase c = repo.saveCase(new InterfaceCase(null, req.casename(), uid, req.colId(),
            req.index(), req.projectId(), req.interfaceId(), req.caseEnv(),
            req.reqParams(), req.reqHeaders(), req.reqQuery(), req.reqBodyForm(), req.reqBodyOther(),
            null, null, null, req.mockVerify(), req.enableScript(), req.testScript(),
            Instant.ofEpochSecond(now), Instant.ofEpochSecond(now)));
        return toCase(c);
    }

    public CaseResponse getCase(long id) {
        return toCase(repo.findCaseById(id).orElseThrow(() -> new NotFoundException("case not found")));
    }

    public List<CaseResponse> listCases(long colId) {
        return repo.findCaseByColId(colId).stream().map(CollectionService::toCase).toList();
    }

    @Transactional public void deleteCase(long id) { repo.deleteCase(id); }
    @Transactional public void updateCaseIndex(long id, int idx) { repo.updateCaseIndex(id, idx); }

    private static CollectionResponse toCol(InterfaceCol c) {
        return new CollectionResponse(c.id(), c.name(), c.desc(), c.projectId(), c.uid(), c.index(), c.checkHttpCodeIs200(), c.checkResponseSchema(), c.checkResponseField(), c.checkScript());
    }

    private static CaseResponse toCase(InterfaceCase c) {
        return new CaseResponse(c.id(), c.casename(), c.colId(), c.projectId(), c.interfaceId(), c.index(), c.caseEnv(), c.reqParams(), c.reqHeaders(), c.reqQuery(), c.reqBodyForm(), c.reqBodyOther(), c.testResBody(), c.testStatus(), c.testResHeader(), c.mockVerify(), c.enableScript(), c.testScript(), c.addTime() == null ? null : c.addTime().getEpochSecond(), c.upTime() == null ? null : c.upTime().getEpochSecond());
    }
}
