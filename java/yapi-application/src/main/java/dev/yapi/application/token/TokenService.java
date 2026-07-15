package dev.yapi.application.token;

import dev.yapi.domain.token.Token;
import dev.yapi.domain.token.TokenRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.HexFormat;

@Service
public class TokenService {

    private final TokenRepository repo;
    private final SecureRandom rng = new SecureRandom();

    public TokenService(TokenRepository repo) {
        this.repo = repo;
    }

    public Token get(long projectId) {
        return repo.findByProjectId(projectId).orElseGet(() -> generate(projectId));
    }

    @Transactional
    public Token generate(long projectId) {
        byte[] bytes = new byte[32];
        rng.nextBytes(bytes);
        String tokenStr = HexFormat.of().formatHex(bytes);
        Token existing = repo.findByProjectId(projectId).orElse(null);
        if (existing == null) {
            return repo.save(new Token(null, projectId, tokenStr));
        }
        repo.update(projectId, tokenStr);
        return repo.findByProjectId(projectId).orElseThrow();
    }

    public Token verify(String token) {
        return repo.findByToken(token).orElse(null);
    }
}
