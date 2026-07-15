package dev.yapi.application.open;

import dev.yapi.api.common.ErrorCode;
import dev.yapi.domain.common.DomainException;
import dev.yapi.domain.token.Token;
import dev.yapi.domain.token.TokenRepository;
import org.springframework.stereotype.Service;

@Service
public class OpenApiService {

    private final TokenRepository tokenRepo;

    public OpenApiService(TokenRepository tokenRepo) {
        this.tokenRepo = tokenRepo;
    }

    public long verifyProjectToken(String token) {
        Token t = tokenRepo.findByToken(token)
            .orElseThrow(() -> new DomainException(ErrorCode.OPEN_TOKEN_INVALID, "无效的项目 token"));
        return t.projectId();
    }
}
