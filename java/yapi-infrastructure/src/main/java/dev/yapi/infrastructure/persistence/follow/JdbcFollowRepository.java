package dev.yapi.infrastructure.persistence.follow;

import dev.yapi.domain.follow.Follow;
import dev.yapi.domain.follow.FollowRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class JdbcFollowRepository implements FollowRepository {

    private static final RowMapper<Follow> MAPPER = (rs, n) -> new Follow(
        rs.getLong("id"), rs.getLong("uid"), rs.getLong("projectid"),
        rs.getString("projectname"), rs.getString("icon"), rs.getString("color")
    );

    private final JdbcTemplate jdbc;

    public JdbcFollowRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Override
    public Optional<Follow> findByUidAndProject(long uid, long projectid) {
        List<Follow> list = jdbc.query("SELECT * FROM follow WHERE uid=? AND projectid=?", MAPPER, uid, projectid);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Override
    public List<Follow> findByUid(long uid) {
        return jdbc.query("SELECT * FROM follow WHERE uid=? ORDER BY id DESC", MAPPER, uid);
    }

    @Override
    public Follow save(Follow f) {
        jdbc.update("INSERT INTO follow (uid, projectid, projectname, icon, color) VALUES (?, ?, ?, ?, ?) " +
            "ON CONFLICT (uid, projectid) DO UPDATE SET projectname=EXCLUDED.projectname, icon=EXCLUDED.icon, color=EXCLUDED.color",
            f.uid(), f.projectid(), f.projectname(), f.icon(), f.color());
        return findByUidAndProject(f.uid(), f.projectid()).orElseThrow();
    }

    @Override
    public void delete(long uid, long projectid) {
        jdbc.update("DELETE FROM follow WHERE uid=? AND projectid=?", uid, projectid);
    }

    @Override
    public boolean exists(long uid, long projectid) {
        Long c = jdbc.queryForObject("SELECT COUNT(*) FROM follow WHERE uid=? AND projectid=?", Long.class, uid, projectid);
        return c != null && c > 0;
    }
}
