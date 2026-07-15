package dev.yapi.infrastructure.persistence.group;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.yapi.api.group.GroupApi.MemberEntry;
import dev.yapi.domain.group.Group;
import dev.yapi.domain.group.GroupRepository;
import org.postgresql.util.PGobject;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class JdbcGroupRepository implements GroupRepository {

    private static final ObjectMapper M = new ObjectMapper();
    private static final RowMapper<Group> MAPPER = (rs, n) -> {
        List<MemberEntry> members = parseMembers(rs.getString("members"));
        return new Group(
            rs.getLong("id"),
            rs.getObject("uid") == null ? null : rs.getLong("uid"),
            rs.getString("group_name"),
            rs.getString("group_desc"),
            rs.getString("type"),
            members,
            parseJson(rs.getString("custom_field1")),
            null,
            null
        );
    };

    private final JdbcTemplate jdbc;

    public JdbcGroupRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Group> findById(long id) {
        List<Group> list = jdbc.query("SELECT * FROM groups WHERE id = ?", MAPPER, id);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Override
    public List<Group> listPublic() {
        return jdbc.query("SELECT * FROM groups WHERE type = 'public' ORDER BY id DESC", MAPPER);
    }

    @Override
    public List<Group> searchByKeyword(String keyword) {
        return jdbc.query("SELECT * FROM groups WHERE group_name ILIKE ? LIMIT 10", MAPPER, "%" + keyword + "%");
    }

    @Override
    public Group save(Group group) {
        long now = Instant.now().getEpochSecond();
        KeyHolder kh = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                "INSERT INTO groups (uid, group_name, group_desc, type, members, custom_field1, add_time, up_time) " +
                    "VALUES (?, ?, ?, ?, ?::jsonb, ?::jsonb, ?, ?)",
                new String[]{"id"});
            ps.setObject(1, group.uid());
            ps.setString(2, group.groupName());
            ps.setString(3, group.groupDesc());
            ps.setString(4, group.type() == null ? "public" : group.type());
            ps.setString(5, toJson(group.members()));
            ps.setString(6, group.customField1() == null ? null : group.customField1().toString());
            ps.setLong(7, now);
            ps.setLong(8, now);
            return ps;
        }, kh);
        Number key = kh.getKey();
        long id = key == null ? 0L : key.longValue();
        return new Group(id, group.uid(), group.groupName(), group.groupDesc(), group.type(),
            group.members(), group.customField1(), Instant.ofEpochSecond(now), Instant.ofEpochSecond(now));
    }

    @Override
    public void update(Group group) {
        long now = Instant.now().getEpochSecond();
        jdbc.update("UPDATE groups SET group_name=?, group_desc=?, type=?, members=?::jsonb, custom_field1=?::jsonb, up_time=? WHERE id=?",
            group.groupName(), group.groupDesc(), group.type(), toJson(group.members()),
            group.customField1() == null ? null : group.customField1().toString(),
            now, group.id());
    }

    @Override
    public void delete(long id) {
        jdbc.update("DELETE FROM groups WHERE id=?", id);
    }

    @Override
    public boolean existsByGroupName(String name) {
        Long c = jdbc.queryForObject("SELECT COUNT(*) FROM groups WHERE group_name = ?", Long.class, name);
        return c != null && c > 0;
    }

    @Override
    public void addMember(long groupId, Group.Member member) {
        Group g = findById(groupId).orElseThrow();
        List<MemberEntry> members = new ArrayList<>(g.members() == null ? List.of() : g.members());
        // 去重
        if (members.stream().anyMatch(m -> m.uid() == member.uid())) {
            return;
        }
        members.add(new MemberEntry(member.uid(), member.role(), member.username(), member.email()));
        long now = Instant.now().getEpochSecond();
        jdbc.update("UPDATE groups SET members=?::jsonb, up_time=? WHERE id=?", toJson(members), now, groupId);
    }

    @Override
    public void removeMember(long groupId, long uid) {
        Group g = findById(groupId).orElseThrow();
        List<MemberEntry> members = new ArrayList<>(g.members() == null ? List.of() : g.members());
        members.removeIf(m -> m.uid() == uid);
        long now = Instant.now().getEpochSecond();
        jdbc.update("UPDATE groups SET members=?::jsonb, up_time=? WHERE id=?", toJson(members), now, groupId);
    }

    @Override
    public void changeMemberRole(long groupId, long uid, String role) {
        Group g = findById(groupId).orElseThrow();
        List<MemberEntry> members = new ArrayList<>(g.members() == null ? List.of() : g.members());
        for (int i = 0; i < members.size(); i++) {
            MemberEntry m = members.get(i);
            if (m.uid() == uid) {
                members.set(i, new MemberEntry(m.uid(), role, m.username(), m.email()));
                break;
            }
        }
        long now = Instant.now().getEpochSecond();
        jdbc.update("UPDATE groups SET members=?::jsonb, up_time=? WHERE id=?", toJson(members), now, groupId);
    }

    @Override
    public boolean hasMember(long groupId, long uid) {
        Group g = findById(groupId).orElse(null);
        if (g == null) return false;
        if (g.uid() != null && g.uid() == uid) return true;
        return g.members() != null && g.members().stream().anyMatch(m -> m.uid() == uid);
    }

    @Override
    public long countPublic() {
        Long c = jdbc.queryForObject("SELECT COUNT(*) FROM groups WHERE type = 'public'", Long.class);
        return c == null ? 0 : c;
    }

    private static List<MemberEntry> parseMembers(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            JsonNode tree = M.readTree(json);
            List<MemberEntry> result = new ArrayList<>();
            for (JsonNode el : tree) {
                result.add(new MemberEntry(
                    el.has("uid") ? el.get("uid").asLong() : 0,
                    el.has("role") ? el.get("role").asText() : null,
                    el.has("username") ? el.get("username").asText() : null,
                    el.has("email") ? el.get("email").asText() : null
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
