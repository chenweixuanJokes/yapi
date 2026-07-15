package dev.yapi.domain.token;

import java.util.Optional;

public interface TokenRepository {
    Optional<Token> findByProjectId(long projectId);
    Optional<Token> findByToken(String token);
    Token save(Token token);
    void update(long projectId, String token);
}
