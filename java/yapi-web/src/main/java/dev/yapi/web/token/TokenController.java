package dev.yapi.web.token;

import dev.yapi.application.token.TokenService;
import dev.yapi.domain.token.Token;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Project Token", description = "项目开放接口 token")
@RestController
@RequestMapping("/api/v1/projects/{pid}/token")
public class TokenController {

    private final TokenService service;

    public TokenController(TokenService service) { this.service = service; }

    @GetMapping
    public Token get(@PathVariable long pid) { return service.get(pid); }

    @PostMapping("/regenerate")
    public Token regenerate(@PathVariable long pid) { return service.generate(pid); }
}
