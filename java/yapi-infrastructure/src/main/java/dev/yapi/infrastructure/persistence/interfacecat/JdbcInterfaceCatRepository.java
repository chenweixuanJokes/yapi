package dev.yapi.infrastructure.persistence.interfacecat;

import dev.yapi.domain.interfacecat.InterfaceCat;
import dev.yapi.domain.interfacecat.InterfaceCatRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public class JdbcInterfaceCatRepository implements InterfaceCatRepository {

    private static final RowMapper<InterfaceCat> MAPPER = (rs, n) -> new InterfaceCat(
        rs.getLong("id"),
        rs.getString("name"),
        rs.getLong("uid"),
        rs.getLong("project_id"),
        rs.getString("description"),
        rs.getInt("index"),
        null, null
    );

    private final JdbcTemplate jdbc;

    public JdbcInterfaceCatRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Override
    public Optional<InterfaceCat> findById(long id) {
        List<InterfaceCat> list = jdbc.query("SELECT * FROM interface_cat WHERE id = ?", MAPPER, id);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Override
    public List<InterfaceCat> findByProjectId(long projectId) {
        return jdbc.query("SELECT * FROM interface_cat WHERE project_id = ? ORDER BY \"index\"", MAPPER, projectId);
    }

    @Override
    public InterfaceCat save(InterfaceCat cat) {
        long now = Instant.now().getEpochSecond();
        KeyHolder kh = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                "INSERT INTO interface_cat (name, uid, project_id, description, \"index\", add_time, up_time) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?)", new String[]{"id"});
            ps.setString(1, cat.name());
            ps.setLong(2, cat.uid());
            ps.setLong(3, cat.projectId());
            ps.setString(4, cat.desc());
            ps.setInt(5, cat.index() == null ? 0 : cat.index());
            ps.setLong(6, now);
            ps.setLong(7, now);
            return ps;
        }, kh);
        Number key = kh.getKey();
        long id = key == null ? 0L : key.longValue();
        return new InterfaceCat(id, cat.name(), cat.uid(), cat.projectId(), cat.desc(), cat.index(),
            Instant.ofEpochSecond(now), Instant.ofEpochSecond(now));
    }

    @Override
    public void update(InterfaceCat cat) {
        long now = Instant.now().getEpochSecond();
        jdbc.update("UPDATE interface_cat SET name=?, description=?, \"index\"=?, up_time=? WHERE id=?",
            cat.name(), cat.desc(), cat.index() == null ? 0 : cat.index(), now, cat.id());
    }

    @Override
    public void delete(long id) { jdbc.update("DELETE FROM interface_cat WHERE id=?", id); }

    @Override
    public void deleteByProjectId(long projectId) {
        jdbc.update("DELETE FROM interface_cat WHERE project_id=?", projectId);
    }

    @Override
    public void updateIndex(long id, int index) {
        jdbc.update("UPDATE interface_cat SET \"index\"=? WHERE id=?", index, id);
    }
}
