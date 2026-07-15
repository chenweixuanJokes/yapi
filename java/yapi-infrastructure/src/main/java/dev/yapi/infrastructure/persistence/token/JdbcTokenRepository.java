package dev.yapi.infrastructure.persistence.token;

import dev.yapi.domain.token.Token;
import dev.yapi.domain.token.TokenRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class JdbcTokenRepository implements TokenRepository {

    private static final RowMapper<Token> MAPPER = (rs, n) -> new Token(
        rs.getLong("id"), rs.getLong("project_id"), rs.getString("token")
    );

    private final JdbcTemplate jdbc;

    public JdbcTokenRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Override
    public Optional<Token> findByProjectId(long projectId) {
        List<Token> list = jdbc.query("SELECT * FROM token WHERE project_id=?", MAPPER, projectId);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Override
    public Optional<Token> findByToken(String token) {
        List<Token> list = jdbc.query("SELECT * FROM token WHERE token=?", MAPPER, token);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Override
    public Token save(Token t) {
        jdbc.update("INSERT INTO token (project_id, token) VALUES (?, ?) " +
            "ON CONFLICT (project_id) DO UPDATE SET token=EXCLUDED.token",
            t.projectId(), t.token());
        return findByProjectId(t.projectId()).orElseThrow();
    }

    @Override
    public void update(long projectId, String token) {
        jdbc.update("UPDATE token SET token=? WHERE project_id=?", token, projectId);
    }
}
