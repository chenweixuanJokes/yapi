package dev.yapi.domain.collection;

import java.util.List;
import java.util.Optional;

public interface CollectionRepository {
    Optional<InterfaceCol> findColById(long id);
    List<InterfaceCol> findColByProjectId(long projectId);
    InterfaceCol saveCol(InterfaceCol col);
    void updateCol(InterfaceCol col);
    void deleteCol(long id);
    void updateColIndex(long id, int index);

    Optional<InterfaceCase> findCaseById(long id);
    List<InterfaceCase> findCaseByColId(long colId);
    InterfaceCase saveCase(InterfaceCase c);
    void updateCase(InterfaceCase c);
    void deleteCase(long id);
    void updateCaseIndex(long id, int index);
}
