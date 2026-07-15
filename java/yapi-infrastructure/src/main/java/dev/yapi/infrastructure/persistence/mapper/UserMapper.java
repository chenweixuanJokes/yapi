package dev.yapi.infrastructure.persistence.mapper;

import dev.yapi.infrastructure.persistence.entity.UserPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface UserMapper {

    UserPO findById(@Param("id") long id);

    UserPO findByEmail(@Param("email") String email);

    /** 调试：用 literal SQL 查找 alice。 */
    @org.apache.ibatis.annotations.Select("SELECT id, email FROM users WHERE id = 4")
    java.util.Map<String, Object> debugFindAlice();

    /** 调试：literal string comparison。 */
    @org.apache.ibatis.annotations.Select("SELECT id, email FROM users WHERE email = 'alice@example.com'")
    java.util.List<java.util.Map<String, Object>> debugFindByLiteralEmail();

    /** 调试：列出全部 user（不带条件）。 */
    java.util.List<dev.yapi.infrastructure.persistence.entity.UserPO> listAllForDebug();

    /** 调试：根据 email 取原始 char[] 长度。 */
    java.util.Map<String, Object> debugEmailInfo(@Param("id") long id);

    long countByEmail(@Param("email") String email);

    java.util.List<dev.yapi.infrastructure.persistence.entity.UserPO> findAllByEmail(@Param("email") String email);

    long countAll();

    List<UserPO> listWithPaging(@Param("offset") int offset, @Param("size") int size);

    List<UserPO> search(@Param("keyword") String keyword);

    List<UserPO> listAll();

    int insert(UserPO user);

    int update(UserPO user);

    int updatePassword(@Param("id") long id, @Param("password") String passwordHash);

    int updateStudy(@Param("id") long id, @Param("study") boolean study);

    int delete(@Param("id") long id);
}
