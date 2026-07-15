package dev.yapi.infrastructure.persistence.user;

import dev.yapi.domain.user.User;
import dev.yapi.domain.user.UserRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * 用 JdbcTemplate 实现的 UserRepository（绕过 MyBatis 排查问题）。
 * 与 {@link UserRepositoryImpl} 二选一注册；这里覆盖默认实现。
 */
@Repository
public class JdbcUserRepository implements UserRepository {

    private static final RowMapper<User> MAPPER = (rs, n) -> new User(
        rs.getLong("id"),
        rs.getString("username"),
        rs.getString("password"),
        rs.getString("email"),
        rs.getString("passsalt"),
        rs.getBoolean("study"),
        rs.getString("role"),
        rs.getString("type"),
        rs.getObject("add_time") == null ? null : Instant.ofEpochSecond(rs.getLong("add_time")),
        rs.getObject("up_time") == null ? null : Instant.ofEpochSecond(rs.getLong("up_time"))
    );

    private final JdbcTemplate jdbc;

    public JdbcUserRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<User> findById(long id) {
        List<User> list = jdbc.query("SELECT id, username, password, email, passsalt, study, role, type, add_time, up_time FROM users WHERE id = ?", MAPPER, id);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Override
    public Optional<User> findByEmail(String email) {
        List<User> list = jdbc.query("SELECT id, username, password, email, passsalt, study, role, type, add_time, up_time FROM users WHERE email = ?", MAPPER, email);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Override
    public boolean existsByEmail(String email) {
        Long c = jdbc.queryForObject("SELECT COUNT(*) FROM users WHERE email = ?", Long.class, email);
        return c != null && c > 0;
    }

    @Override
    public User save(User user) {
        long now = Instant.now().getEpochSecond();
        Long addTime = user.addTime() == null ? now : user.addTime().getEpochSecond();
        Long upTime = user.upTime() == null ? now : user.upTime().getEpochSecond();
        String sql = "INSERT INTO users (username, password, email, passsalt, study, role, type, add_time, up_time) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        KeyHolder kh = new GeneratedKeyHolder();
        jdbc.update(con -> {
            // 只返回 id 列作为 generated key（PG JDBC 默认返回全部列）
            PreparedStatement ps = con.prepareStatement(sql, new String[]{"id"});
            ps.setString(1, user.username());
            ps.setString(2, user.password());
            ps.setString(3, user.email());
            ps.setString(4, user.passsalt());
            ps.setBoolean(5, user.study());
            ps.setString(6, user.role());
            ps.setString(7, user.type());
            ps.setLong(8, addTime);
            ps.setLong(9, upTime);
            return ps;
        }, kh);
        Number key = kh.getKey();
        long id = key == null ? 0L : key.longValue();
        return new User(id, user.username(), user.password(), user.email(), user.passsalt(),
            user.study(), user.role(), user.type(),
            Instant.ofEpochSecond(addTime), Instant.ofEpochSecond(upTime));
    }

    @Override
    public void update(User user) {
        jdbc.update("UPDATE users SET username=?, password=?, passsalt=?, study=?, role=?, type=?, up_time=EXTRACT(EPOCH FROM NOW())::bigint WHERE id=?",
            user.username(), user.password(), user.passsalt(), user.study(), user.role(), user.type(), user.id());
    }

    @Override
    public void updatePassword(long id, String newPasswordHash) {
        jdbc.update("UPDATE users SET password=?, up_time=EXTRACT(EPOCH FROM NOW())::bigint WHERE id=?", newPasswordHash, id);
    }

    @Override
    public void updateStudy(long id, boolean study) {
        jdbc.update("UPDATE users SET study=?, up_time=EXTRACT(EPOCH FROM NOW())::bigint WHERE id=?", study, id);
    }

    @Override
    public void delete(long id) {
        jdbc.update("DELETE FROM users WHERE id=?", id);
    }

    @Override
    public List<User> listAll() {
        return jdbc.query("SELECT id, username, password, email, passsalt, study, role, type, add_time, up_time FROM users ORDER BY id DESC", MAPPER);
    }

    @Override
    public List<User> searchByKeyword(String keyword) {
        return jdbc.query("SELECT id, username, password, email, passsalt, study, role, type, add_time, up_time FROM users WHERE username ILIKE ? OR email ILIKE ? ORDER BY id DESC LIMIT 10",
            MAPPER, "%" + keyword + "%", "%" + keyword + "%");
    }

    @Override
    public List<User> listWithPaging(int page, int size) {
        int offset = Math.max(0, (page - 1) * size);
        return jdbc.query("SELECT id, username, password, email, passsalt, study, role, type, add_time, up_time FROM users ORDER BY id DESC LIMIT ? OFFSET ?",
            MAPPER, size, offset);
    }

    @Override
    public long count() {
        Long c = jdbc.queryForObject("SELECT COUNT(*) FROM users", Long.class);
        return c == null ? 0 : c;
    }

    @Override
    public Optional<User> findByEmailAndPassword(String email, String passwordHash) {
        return findByEmail(email).filter(u -> passwordHash.equals(u.password()));
    }
}
