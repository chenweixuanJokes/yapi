package dev.yapi.domain.interfacecat;

import java.util.List;
import java.util.Optional;

public interface InterfaceCatRepository {

    Optional<InterfaceCat> findById(long id);

    List<InterfaceCat> findByProjectId(long projectId);

    InterfaceCat save(InterfaceCat cat);

    void update(InterfaceCat cat);

    void delete(long id);

    void deleteByProjectId(long projectId);

    void updateIndex(long id, int index);
}
