package dev.yapi.infrastructure.persistence.collection;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.yapi.domain.collection.CollectionRepository;
import dev.yapi.domain.collection.InterfaceCase;
import dev.yapi.domain.collection.InterfaceCol;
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
public class JdbcCollectionRepository implements CollectionRepository {

    private static final ObjectMapper M = new ObjectMapper();

    private static final RowMapper<InterfaceCol> COL_MAPPER = (rs, n) -> new InterfaceCol(
        rs.getLong("id"),
        rs.getString("name"),
        rs.getLong("uid"),
        rs.getLong("project_id"),
        rs.getString("description"),
        rs.getInt("index"),
        rs.getString("test_report"),
        rs.getBoolean("check_http_code_is_200"),
        rs.getBoolean("check_response_schema"),
        parseJson(rs.getString("check_response_field")),
        parseJson(rs.getString("check_script")),
        null, null
    );

    private static final RowMapper<InterfaceCase> CASE_MAPPER = (rs, n) -> new InterfaceCase(
        rs.getLong("id"),
        rs.getString("casename"),
        rs.getLong("uid"),
        rs.getLong("col_id"),
        rs.getInt("index"),
        rs.getLong("project_id"),
        rs.getLong("interface_id"),
        rs.getString("case_env"),
        parseJson(rs.getString("req_params")),
        parseJson(rs.getString("req_headers")),
        parseJson(rs.getString("req_query")),
        parseJson(rs.getString("req_body_form")),
        rs.getString("req_body_other"),
        rs.getString("test_res_body"),
        rs.getString("test_status"),
        parseJson(rs.getString("test_res_header")),
        rs.getBoolean("mock_verify"),
        rs.getBoolean("enable_script"),
        rs.getString("test_script"),
        null, null
    );

    private final JdbcTemplate jdbc;

    public JdbcCollectionRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Override
    public Optional<InterfaceCol> findColById(long id) {
        List<InterfaceCol> list = jdbc.query("SELECT * FROM interface_col WHERE id=?", COL_MAPPER, id);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Override
    public List<InterfaceCol> findColByProjectId(long projectId) {
        return jdbc.query("SELECT * FROM interface_col WHERE project_id=? ORDER BY \"index\"", COL_MAPPER, projectId);
    }

    @Override
    public InterfaceCol saveCol(InterfaceCol col) {
        long now = Instant.now().getEpochSecond();
        KeyHolder kh = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                "INSERT INTO interface_col (name, uid, project_id, description, \"index\", test_report, " +
                    "check_http_code_is_200, check_response_schema, check_response_field, check_script, add_time, up_time) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?::jsonb, ?::jsonb, ?, ?)", new String[]{"id"});
            int k = 1;
            ps.setString(k++, col.name());
            ps.setLong(k++, col.uid());
            ps.setLong(k++, col.projectId());
            ps.setString(k++, col.desc());
            ps.setInt(k++, col.index() == null ? 0 : col.index());
            ps.setString(k++, col.testReport() == null ? "{}" : col.testReport());
            ps.setBoolean(k++, col.checkHttpCodeIs200() != null && col.checkHttpCodeIs200());
            ps.setBoolean(k++, col.checkResponseSchema() != null && col.checkResponseSchema());
            ps.setString(k++, col.checkResponseField() == null ? "{}" : col.checkResponseField().toString());
            ps.setString(k++, col.checkScript() == null ? "{}" : col.checkScript().toString());
            ps.setLong(k++, now);
            ps.setLong(k++, now);
            return ps;
        }, kh);
        Number key = kh.getKey();
        long id = key == null ? 0L : key.longValue();
        return new InterfaceCol(id, col.name(), col.uid(), col.projectId(), col.desc(), col.index(),
            col.testReport(), col.checkHttpCodeIs200(), col.checkResponseSchema(),
            col.checkResponseField(), col.checkScript(),
            Instant.ofEpochSecond(now), Instant.ofEpochSecond(now));
    }

    @Override
    public void updateCol(InterfaceCol col) {
        long now = Instant.now().getEpochSecond();
        jdbc.update("UPDATE interface_col SET name=?, description=?, \"index\"=?, " +
                "check_http_code_is_200=?, check_response_schema=?, check_response_field=?::jsonb, check_script=?::jsonb, up_time=? WHERE id=?",
            col.name(), col.desc(), col.index() == null ? 0 : col.index(),
            col.checkHttpCodeIs200() != null && col.checkHttpCodeIs200(),
            col.checkResponseSchema() != null && col.checkResponseSchema(),
            col.checkResponseField() == null ? "{}" : col.checkResponseField().toString(),
            col.checkScript() == null ? "{}" : col.checkScript().toString(),
            now, col.id());
    }

    @Override
    public void deleteCol(long id) { jdbc.update("DELETE FROM interface_col WHERE id=?", id); }

    @Override
    public void updateColIndex(long id, int index) {
        jdbc.update("UPDATE interface_col SET \"index\"=? WHERE id=?", index, id);
    }

    @Override
    public Optional<InterfaceCase> findCaseById(long id) {
        List<InterfaceCase> list = jdbc.query("SELECT * FROM interface_case WHERE id=?", CASE_MAPPER, id);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Override
    public List<InterfaceCase> findCaseByColId(long colId) {
        return jdbc.query("SELECT * FROM interface_case WHERE col_id=? ORDER BY \"index\"", CASE_MAPPER, colId);
    }

    @Override
    public InterfaceCase saveCase(InterfaceCase c) {
        long now = Instant.now().getEpochSecond();
        KeyHolder kh = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                "INSERT INTO interface_case (casename, uid, col_id, \"index\", project_id, interface_id, case_env, " +
                    "req_params, req_headers, req_query, req_body_form, req_body_other, test_res_body, test_status, " +
                    "test_res_header, mock_verify, enable_script, test_script, add_time, up_time) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?, ?::jsonb, ?::jsonb, ?::jsonb, ?::jsonb, ?, ?, ?, ?::jsonb, ?, ?, ?, ?, ?)",
                new String[]{"id"});
            int k = 1;
            ps.setString(k++, c.casename());
            ps.setLong(k++, c.uid());
            ps.setLong(k++, c.colId());
            ps.setInt(k++, c.index() == null ? 0 : c.index());
            ps.setLong(k++, c.projectId());
            ps.setLong(k++, c.interfaceId());
            ps.setString(k++, c.caseEnv());
            ps.setString(k++, c.reqParams() == null ? "[]" : c.reqParams().toString());
            ps.setString(k++, c.reqHeaders() == null ? "[]" : c.reqHeaders().toString());
            ps.setString(k++, c.reqQuery() == null ? "[]" : c.reqQuery().toString());
            ps.setString(k++, c.reqBodyForm() == null ? "[]" : c.reqBodyForm().toString());
            ps.setString(k++, c.reqBodyOther());
            ps.setString(k++, c.testResBody());
            ps.setString(k++, c.testStatus());
            ps.setString(k++, c.testResHeader() == null ? "{}" : c.testResHeader().toString());
            ps.setBoolean(k++, c.mockVerify() != null && c.mockVerify());
            ps.setBoolean(k++, c.enableScript() != null && c.enableScript());
            ps.setString(k++, c.testScript());
            ps.setLong(k++, now);
            ps.setLong(k++, now);
            return ps;
        }, kh);
        Number key = kh.getKey();
        long id = key == null ? 0L : key.longValue();
        return new InterfaceCase(id, c.casename(), c.uid(), c.colId(), c.index(),
            c.projectId(), c.interfaceId(), c.caseEnv(),
            c.reqParams(), c.reqHeaders(), c.reqQuery(), c.reqBodyForm(), c.reqBodyOther(),
            c.testResBody(), c.testStatus(), c.testResHeader(),
            c.mockVerify(), c.enableScript(), c.testScript(),
            Instant.ofEpochSecond(now), Instant.ofEpochSecond(now));
    }

    @Override
    public void updateCase(InterfaceCase c) {
        long now = Instant.now().getEpochSecond();
        jdbc.update("UPDATE interface_case SET casename=?, \"index\"=?, case_env=?, " +
                "req_params=?::jsonb, req_headers=?::jsonb, req_query=?::jsonb, req_body_form=?::jsonb, " +
                "req_body_other=?, test_res_body=?, test_status=?, test_res_header=?::jsonb, mock_verify=?, enable_script=?, test_script=?, up_time=? WHERE id=?",
            c.casename(), c.index() == null ? 0 : c.index(), c.caseEnv(),
            c.reqParams() == null ? "[]" : c.reqParams().toString(),
            c.reqHeaders() == null ? "[]" : c.reqHeaders().toString(),
            c.reqQuery() == null ? "[]" : c.reqQuery().toString(),
            c.reqBodyForm() == null ? "[]" : c.reqBodyForm().toString(),
            c.reqBodyOther(), c.testResBody(), c.testStatus(),
            c.testResHeader() == null ? "{}" : c.testResHeader().toString(),
            c.mockVerify(), c.enableScript(), c.testScript(), now, c.id());
    }

    @Override
    public void deleteCase(long id) { jdbc.update("DELETE FROM interface_case WHERE id=?", id); }

    @Override
    public void updateCaseIndex(long id, int index) {
        jdbc.update("UPDATE interface_case SET \"index\"=? WHERE id=?", index, id);
    }

    private static JsonNode parseJson(String s) {
        if (s == null || s.isBlank()) return null;
        try { return M.readTree(s); } catch (Exception e) { return null; }
    }
}
