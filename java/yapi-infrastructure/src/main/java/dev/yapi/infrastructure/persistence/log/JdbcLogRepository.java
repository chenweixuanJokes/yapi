package dev.yapi.infrastructure.persistence.log;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.yapi.domain.log.Log;
import dev.yapi.domain.log.LogRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.time.Instant;
import java.util.List;

@Repository
public class JdbcLogRepository implements LogRepository {

    private static final ObjectMapper M = new ObjectMapper();
    private static final RowMapper<Log> MAPPER = (rs, n) -> new Log(
        rs.getLong("id"),
        rs.getLong("uid"),
        rs.getLong("typeid"),
        rs.getString("type"),
        rs.getString("content"),
        rs.getString("username"),
        parseJson(rs.getString("data")),
        null
    );

    private final JdbcTemplate jdbc;

    public JdbcLogRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Override
    public Log save(Log log) {
        long now = Instant.now().getEpochSecond();
        KeyHolder kh = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                "INSERT INTO log (uid, typeid, type, content, username, data, add_time) " +
                    "VALUES (?, ?, ?, ?, ?, ?::jsonb, ?)", new String[]{"id"});
            ps.setLong(1, log.uid());
            ps.setLong(2, log.typeid());
            ps.setString(3, log.type());
            ps.setString(4, log.content());
            ps.setString(5, log.username());
            ps.setString(6, log.data() == null ? "{}" : log.data().toString());
            ps.setLong(7, now);
            return ps;
        }, kh);
        Number key = kh.getKey();
        long id = key == null ? 0L : key.longValue();
        return new Log(id, log.uid(), log.typeid(), log.type(), log.content(), log.username(),
            log.data(), Instant.ofEpochSecond(now));
    }

    @Override
    public List<Log> findByTypeAndTypeid(String type, long typeid, int page, int size) {
        int offset = Math.max(0, (page - 1) * size);
        return jdbc.query("SELECT * FROM log WHERE type=? AND typeid=? ORDER BY add_time DESC LIMIT ? OFFSET ?",
            MAPPER, type, typeid, size, offset);
    }

    @Override
    public long countByTypeAndTypeid(String type, long typeid) {
        Long c = jdbc.queryForObject("SELECT COUNT(*) FROM log WHERE type=? AND typeid=?", Long.class, type, typeid);
        return c == null ? 0 : c;
    }

    @Override
    public List<Log> findByUid(long uid, int page, int size) {
        int offset = Math.max(0, (page - 1) * size);
        return jdbc.query("SELECT * FROM log WHERE uid=? ORDER BY add_time DESC LIMIT ? OFFSET ?",
            MAPPER, uid, size, offset);
    }

    @Override
    public long countByUid(long uid) {
        Long c = jdbc.queryForObject("SELECT COUNT(*) FROM log WHERE uid=?", Long.class, uid);
        return c == null ? 0 : c;
    }

    private static JsonNode parseJson(String s) {
        if (s == null || s.isBlank()) return null;
        try { return M.readTree(s); } catch (Exception e) { return null; }
    }
}
