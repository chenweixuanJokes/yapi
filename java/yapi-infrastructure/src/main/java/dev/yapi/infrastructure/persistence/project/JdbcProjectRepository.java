package dev.yapi.infrastructure.persistence.project;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.yapi.domain.project.Project;
import dev.yapi.domain.project.ProjectRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class JdbcProjectRepository implements ProjectRepository {

    private static final ObjectMapper M = new ObjectMapper();

    private static final RowMapper<Project> MAPPER = (rs, n) -> new Project(
        rs.getLong("id"),
        rs.getLong("uid"),
        rs.getString("name"),
        rs.getString("basepath"),
        rs.getBoolean("switch_notice"),
        rs.getString("description"),
        rs.getLong("group_id"),
        rs.getString("project_type"),
        parseMembers(rs.getString("members")),
        parseJson(rs.getString("env")),
        rs.getString("icon"),
        rs.getString("color"),
        rs.getString("pre_script"),
        rs.getString("after_script"),
        rs.getString("project_mock_script"),
        rs.getBoolean("is_mock_open"),
        rs.getBoolean("strice"),
        rs.getBoolean("is_json5"),
        parseJson(rs.getString("tag")),
        null,
        null
    );

    private final JdbcTemplate jdbc;

    public JdbcProjectRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Project> findById(long id) {
        List<Project> list = jdbc.query("SELECT * FROM projects WHERE id = ?", MAPPER, id);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Override
    public List<Project> findByGroupId(long groupId) {
        return jdbc.query("SELECT * FROM projects WHERE group_id = ? ORDER BY id DESC", MAPPER, groupId);
    }

    @Override
    public List<Project> searchByKeyword(String keyword) {
        return jdbc.query("SELECT * FROM projects WHERE name ILIKE ? LIMIT 10", MAPPER, "%" + keyword + "%");
    }

    @Override
    public Project save(Project p) {
        long now = Instant.now().getEpochSecond();
        KeyHolder kh = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                "INSERT INTO projects (uid, name, basepath, switch_notice, description, group_id, project_type, " +
                    "members, env, icon, color, pre_script, after_script, project_mock_script, is_mock_open, strice, is_json5, tag, add_time, up_time) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?, ?::jsonb, ?::jsonb, ?, ?, ?, ?, ?, ?, ?, ?, ?::jsonb, ?, ?)",
                new String[]{"id"});
            int i = 1;
            ps.setLong(i++, p.uid());
            ps.setString(i++, p.name());
            ps.setString(i++, p.basepath());
            ps.setBoolean(i++, p.switchNotice() == null ? true : p.switchNotice());
            ps.setString(i++, p.description());
            ps.setLong(i++, p.groupId());
            ps.setString(i++, p.projectType());
            ps.setString(i++, toJson(p.members()));
            ps.setString(i++, p.env() == null ? "[]" : p.env().toString());
            ps.setString(i++, p.icon());
            ps.setString(i++, p.color());
            ps.setString(i++, p.preScript());
            ps.setString(i++, p.afterScript());
            ps.setString(i++, p.projectMockScript());
            ps.setBoolean(i++, p.isMockOpen() == null ? false : p.isMockOpen());
            ps.setBoolean(i++, p.strice() == null ? false : p.strice());
            ps.setBoolean(i++, p.isJson5() == null ? true : p.isJson5());
            ps.setString(i++, p.tag() == null ? "[]" : p.tag().toString());
            ps.setLong(i++, now);
            ps.setLong(i++, now);
            return ps;
        }, kh);
        Number key = kh.getKey();
        long id = key == null ? 0L : key.longValue();
        return new Project(id, p.uid(), p.name(), p.basepath(), p.switchNotice(), p.description(),
            p.groupId(), p.projectType(), p.members(), p.env(), p.icon(), p.color(),
            p.preScript(), p.afterScript(), p.projectMockScript(), p.isMockOpen(), p.strice(), p.isJson5(),
            p.tag(), Instant.ofEpochSecond(now), Instant.ofEpochSecond(now));
    }

    @Override
    public void update(Project p) {
        long now = Instant.now().getEpochSecond();
        jdbc.update("UPDATE projects SET name=?, basepath=?, description=?, icon=?, color=?, switch_notice=?, " +
                "env=?::jsonb, tag=?::jsonb, is_mock_open=?, strice=?, pre_script=?, after_script=?, project_mock_script=?, up_time=? WHERE id=?",
            p.name(), p.basepath(), p.description(), p.icon(), p.color(),
            p.switchNotice() == null ? true : p.switchNotice(),
            p.env() == null ? "[]" : p.env().toString(),
            p.tag() == null ? "[]" : p.tag().toString(),
            p.isMockOpen(), p.strice(), p.preScript(), p.afterScript(), p.projectMockScript(), now, p.id());
    }

    @Override
    public void updateEnv(long projectId, com.fasterxml.jackson.databind.JsonNode env) {
        long now = Instant.now().getEpochSecond();
        jdbc.update("UPDATE projects SET env=?::jsonb, up_time=? WHERE id=?",
            env == null ? "[]" : env.toString(), now, projectId);
    }

    @Override
    public void delete(long id) { jdbc.update("DELETE FROM projects WHERE id=?", id); }

    @Override
    public void deleteByGroupId(long groupId) { jdbc.update("DELETE FROM projects WHERE group_id=?", groupId); }

    @Override
    public boolean existsByNameInGroup(String name, long groupId) {
        Long c = jdbc.queryForObject("SELECT COUNT(*) FROM projects WHERE name=? AND group_id=?", Long.class, name, groupId);
        return c != null && c > 0;
    }

    @Override
    public void addMember(long projectId, Project.Member member) {
        Project p = findById(projectId).orElseThrow();
        List<Project.Member> members = new ArrayList<>(p.members() == null ? List.of() : p.members());
        if (members.stream().anyMatch(m -> m.uid() == member.uid())) return;
        members.add(member);
        long now = Instant.now().getEpochSecond();
        jdbc.update("UPDATE projects SET members=?::jsonb, up_time=? WHERE id=?", toJson(members), now, projectId);
    }

    @Override
    public void removeMember(long projectId, long uid) {
        Project p = findById(projectId).orElseThrow();
        List<Project.Member> members = new ArrayList<>(p.members() == null ? List.of() : p.members());
        members.removeIf(m -> m.uid() == uid);
        long now = Instant.now().getEpochSecond();
        jdbc.update("UPDATE projects SET members=?::jsonb, up_time=? WHERE id=?", toJson(members), now, projectId);
    }

    @Override
    public void changeMemberRole(long projectId, long uid, String role) {
        Project p = findById(projectId).orElseThrow();
        List<Project.Member> members = new ArrayList<>(p.members() == null ? List.of() : p.members());
        for (int i = 0; i < members.size(); i++) {
            Project.Member m = members.get(i);
            if (m.uid() == uid) {
                members.set(i, new Project.Member(m.uid(), role, m.username(), m.email(), m.emailNotice()));
                break;
            }
        }
        long now = Instant.now().getEpochSecond();
        jdbc.update("UPDATE projects SET members=?::jsonb, up_time=? WHERE id=?", toJson(members), now, projectId);
    }

    @Override
    public boolean hasMember(long projectId, long uid) {
        Project p = findById(projectId).orElse(null);
        if (p == null) return false;
        if (p.uid() == uid) return true;
        return p.members() != null && p.members().stream().anyMatch(m -> m.uid() == uid);
    }

    private static List<Project.Member> parseMembers(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            JsonNode tree = M.readTree(json);
            List<Project.Member> result = new ArrayList<>();
            for (JsonNode el : tree) {
                result.add(new Project.Member(
                    el.has("uid") ? el.get("uid").asLong() : 0,
                    el.has("role") ? el.get("role").asText() : null,
                    el.has("username") ? el.get("username").asText() : null,
                    el.has("email") ? el.get("email").asText() : null,
                    el.has("email_notice") ? el.get("email_notice").asBoolean() : null
                ));
            }
            return result;
        } catch (JsonProcessingException e) {
            return List.of();
        }
    }

    private static JsonNode parseJson(String json) {
        if (json == null || json.isBlank()) return null;
        try { return M.readTree(json); } catch (JsonProcessingException e) { return null; }
    }

    private static String toJson(Object o) {
        if (o == null) return "[]";
        try { return M.writeValueAsString(o); } catch (JsonProcessingException e) { return "[]"; }
    }
}
