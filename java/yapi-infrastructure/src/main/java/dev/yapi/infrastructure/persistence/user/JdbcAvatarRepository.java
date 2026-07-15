package dev.yapi.infrastructure.persistence.user;

import dev.yapi.domain.user.Avatar;
import dev.yapi.domain.user.AvatarRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class JdbcAvatarRepository implements AvatarRepository {

    private static final RowMapper<Avatar> MAPPER = (rs, n) -> new Avatar(
        rs.getLong("id"),
        rs.getLong("uid"),
        rs.getString("basecode"),
        rs.getString("type")
    );

    private final JdbcTemplate jdbc;

    public JdbcAvatarRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Avatar> findByUid(long uid) {
        List<Avatar> list = jdbc.query("SELECT id, uid, basecode, type FROM avatar WHERE uid = ?", MAPPER, uid);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Override
    public Avatar upsert(long uid, String basecode, String type) {
        jdbc.update("INSERT INTO avatar (uid, basecode, type) VALUES (?, ?, ?) " +
            "ON CONFLICT (uid) DO UPDATE SET basecode = EXCLUDED.basecode, type = EXCLUDED.type",
            uid, basecode, type);
        return findByUid(uid).orElseThrow();
    }
}
