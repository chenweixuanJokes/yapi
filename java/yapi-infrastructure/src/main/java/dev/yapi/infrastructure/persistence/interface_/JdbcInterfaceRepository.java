package dev.yapi.infrastructure.persistence.interface_;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.yapi.domain.interface_.Interface;
import dev.yapi.domain.interface_.InterfaceRepository;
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
public class JdbcInterfaceRepository implements InterfaceRepository {

    private static final ObjectMapper M = new ObjectMapper();

    private static final RowMapper<Interface> MAPPER = (rs, n) -> new Interface(
        rs.getLong("id"),
        rs.getString("title"),
        rs.getLong("uid"),
        rs.getString("path"),
        rs.getString("method"),
        rs.getLong("project_id"),
        rs.getLong("catid"),
        rs.getLong("edit_uid"),
        rs.getString("status"),
        rs.getString("description"),
        rs.getString("markdown"),
        rs.getString("type"),
        parseJson(rs.getString("query_path")),
        parseJson(rs.getString("req_query")),
        parseJson(rs.getString("req_headers")),
        parseJson(rs.getString("req_params")),
        rs.getString("req_body_type"),
        rs.getBoolean("req_body_is_json_schema"),
        parseJson(rs.getString("req_body_form")),
        rs.getString("req_body_other"),
        rs.getString("res_body_type"),
        rs.getString("res_body"),
        rs.getBoolean("res_body_is_json_schema"),
        rs.getString("custom_field_value"),
        rs.getBoolean("api_opened"),
        rs.getInt("index"),
        parseJson(rs.getString("tag")),
        null, null
    );

    private final JdbcTemplate jdbc;

    public JdbcInterfaceRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Override
    public Optional<Interface> findById(long id) {
        List<Interface> list = jdbc.query("SELECT * FROM interfaces WHERE id = ?", MAPPER, id);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Override
    public List<Interface> findByProjectId(long projectId) {
        return jdbc.query("SELECT * FROM interfaces WHERE project_id = ? ORDER BY title", MAPPER, projectId);
    }

    @Override
    public List<Interface> findByCatId(long catId) {
        return jdbc.query("SELECT * FROM interfaces WHERE catid = ? ORDER BY \"index\"", MAPPER, catId);
    }

    @Override
    public List<Interface> findByProjectIdAndPathAndMethod(long projectId, String path, String method) {
        return jdbc.query("SELECT * FROM interfaces WHERE project_id = ? AND path = ? AND method = ?",
            MAPPER, projectId, path, method);
    }

    @Override
    public List<Interface> findVarByProjectIdAndMethod(long projectId, String method) {
        return jdbc.query("SELECT * FROM interfaces WHERE project_id = ? AND method = ? AND type = 'var'",
            MAPPER, projectId, method);
    }

    @Override
    public List<Interface> searchByKeyword(String keyword) {
        return jdbc.query("SELECT * FROM interfaces WHERE title ILIKE ? OR path ILIKE ? LIMIT 10",
            MAPPER, "%" + keyword + "%", "%" + keyword + "%");
    }

    @Override
    public Interface save(Interface i) {
        long now = Instant.now().getEpochSecond();
        KeyHolder kh = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                "INSERT INTO interfaces (title, uid, path, method, project_id, catid, edit_uid, status, description, " +
                    "markdown, type, query_path, req_query, req_headers, req_params, req_body_type, req_body_is_json_schema, " +
                    "req_body_form, req_body_other, res_body_type, res_body, res_body_is_json_schema, custom_field_value, " +
                    "api_opened, \"index\", tag, add_time, up_time) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?::jsonb, ?::jsonb, ?::jsonb, ?::jsonb, ?, ?, ?::jsonb, ?, ?, ?, ?, ?, ?, ?, ?::jsonb, ?, ?)",
                new String[]{"id"});
            int k = 1;
            ps.setString(k++, i.title());
            ps.setLong(k++, i.uid());
            ps.setString(k++, i.path());
            ps.setString(k++, i.method());
            ps.setLong(k++, i.projectId());
            ps.setLong(k++, i.catid());
            ps.setLong(k++, i.editUid() == null ? 0 : i.editUid());
            ps.setString(k++, i.status() == null ? "undone" : i.status());
            ps.setString(k++, i.desc());
            ps.setString(k++, i.markdown());
            ps.setString(k++, i.type() == null ? "static" : i.type());
            ps.setString(k++, i.queryPath() == null ? "{}" : i.queryPath().toString());
            ps.setString(k++, i.reqQuery() == null ? "[]" : i.reqQuery().toString());
            ps.setString(k++, i.reqHeaders() == null ? "[]" : i.reqHeaders().toString());
            ps.setString(k++, i.reqParams() == null ? "[]" : i.reqParams().toString());
            ps.setString(k++, i.reqBodyType());
            ps.setBoolean(k++, i.reqBodyIsJsonSchema() != null && i.reqBodyIsJsonSchema());
            ps.setString(k++, i.reqBodyForm() == null ? "[]" : i.reqBodyForm().toString());
            ps.setString(k++, i.reqBodyOther());
            ps.setString(k++, i.resBodyType());
            ps.setString(k++, i.resBody());
            ps.setBoolean(k++, i.resBodyIsJsonSchema() != null && i.resBodyIsJsonSchema());
            ps.setString(k++, i.customFieldValue());
            ps.setBoolean(k++, i.apiOpened() != null && i.apiOpened());
            ps.setInt(k++, i.index() == null ? 0 : i.index());
            ps.setString(k++, i.tag() == null ? "[]" : i.tag().toString());
            ps.setLong(k++, now);
            ps.setLong(k++, now);
            return ps;
        }, kh);
        Number key = kh.getKey();
        long id = key == null ? 0L : key.longValue();
        return new Interface(id, i.title(), i.uid(), i.path(), i.method(), i.projectId(), i.catid(),
            i.editUid(), i.status(), i.desc(), i.markdown(), i.type(),
            i.queryPath(), i.reqQuery(), i.reqHeaders(), i.reqParams(),
            i.reqBodyType(), i.reqBodyIsJsonSchema(), i.reqBodyForm(), i.reqBodyOther(),
            i.resBodyType(), i.resBody(), i.resBodyIsJsonSchema(),
            i.customFieldValue(), i.apiOpened(), i.index(), i.tag(),
            Instant.ofEpochSecond(now), Instant.ofEpochSecond(now));
    }

    @Override
    public void update(Interface i) {
        long now = Instant.now().getEpochSecond();
        jdbc.update("UPDATE interfaces SET title=?, path=?, method=?, catid=?, status=?, description=?, " +
                "markdown=?, type=?, query_path=?::jsonb, req_query=?::jsonb, req_headers=?::jsonb, req_params=?::jsonb, " +
                "req_body_type=?, req_body_is_json_schema=?, req_body_form=?::jsonb, req_body_other=?, " +
                "res_body_type=?, res_body=?, res_body_is_json_schema=?, custom_field_value=?, api_opened=?, " +
                "\"index\"=?, tag=?::jsonb, up_time=? WHERE id=?",
            i.title(), i.path(), i.method(), i.catid(), i.status(), i.desc(),
            i.markdown(), i.type(),
            i.queryPath() == null ? "{}" : i.queryPath().toString(),
            i.reqQuery() == null ? "[]" : i.reqQuery().toString(),
            i.reqHeaders() == null ? "[]" : i.reqHeaders().toString(),
            i.reqParams() == null ? "[]" : i.reqParams().toString(),
            i.reqBodyType(),
            i.reqBodyIsJsonSchema() != null && i.reqBodyIsJsonSchema(),
            i.reqBodyForm() == null ? "[]" : i.reqBodyForm().toString(),
            i.reqBodyOther(),
            i.resBodyType(), i.resBody(),
            i.resBodyIsJsonSchema() != null && i.resBodyIsJsonSchema(),
            i.customFieldValue(),
            i.apiOpened() != null && i.apiOpened(),
            i.index() == null ? 0 : i.index(),
            i.tag() == null ? "[]" : i.tag().toString(),
            now, i.id());
    }

    @Override
    public void delete(long id) { jdbc.update("DELETE FROM interfaces WHERE id=?", id); }

    @Override
    public void deleteByCatId(long catId) { jdbc.update("DELETE FROM interfaces WHERE catid=?", catId); }

    @Override
    public void deleteByProjectId(long projectId) { jdbc.update("DELETE FROM interfaces WHERE project_id=?", projectId); }

    @Override
    public void updateEditUid(long id, long editUid) {
        jdbc.update("UPDATE interfaces SET edit_uid=?, up_time=EXTRACT(EPOCH FROM NOW())::bigint WHERE id=?", editUid, id);
    }

    @Override
    public void updateIndex(long id, int index) {
        jdbc.update("UPDATE interfaces SET \"index\"=? WHERE id=?", index, id);
    }

    private static JsonNode parseJson(String s) {
        if (s == null || s.isBlank()) return null;
        try { return M.readTree(s); } catch (Exception e) { return null; }
    }
}
