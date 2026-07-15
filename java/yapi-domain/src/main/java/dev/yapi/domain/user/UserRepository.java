package dev.yapi.domain.user;

import java.util.List;
import java.util.Optional;

/**
 * 用户领域端口（Port）。基础设施层提供 MyBatis 实现。
 */
public interface UserRepository {

    Optional<User> findById(long id);

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    User save(User user);

    void update(User user);

    void updatePassword(long id, String newPasswordHash);

    default void debugAfterChangePassword(long id) {}

    void updateStudy(long id, boolean study);

    void delete(long id);

    List<User> listAll();

    List<User> searchByKeyword(String keyword);

    List<User> listWithPaging(int page, int size);

    long count();

    Optional<User> findByEmailAndPassword(String email, String passwordHash);
}
