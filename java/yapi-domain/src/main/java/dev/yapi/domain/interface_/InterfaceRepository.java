package dev.yapi.domain.interface_;

import java.util.List;
import java.util.Optional;

public interface InterfaceRepository {

    Optional<Interface> findById(long id);

    List<Interface> findByProjectId(long projectId);

    List<Interface> findByCatId(long catId);

    List<Interface> findByProjectIdAndPathAndMethod(long projectId, String path, String method);

    /** 仅 type='var' 的接口（用于 mock 动态路由匹配）。 */
    List<Interface> findVarByProjectIdAndMethod(long projectId, String method);

    List<Interface> searchByKeyword(String keyword);

    Interface save(Interface intf);

    void update(Interface intf);

    void delete(long id);

    void deleteByCatId(long catId);

    void deleteByProjectId(long projectId);

    void updateEditUid(long id, long editUid);

    void updateIndex(long id, int index);
}
