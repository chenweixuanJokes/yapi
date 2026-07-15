package dev.yapi.infrastructure.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import dev.yapi.api.common.ApiError;
import dev.yapi.api.common.ErrorCode;
import dev.yapi.application.auth.CurrentUser;
import dev.yapi.application.auth.JwtTokenService;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/** JWT 解析过滤器：从 Authorization 头取 Bearer token，写入 {@code CurrentUser}。 */
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtTokenService jwtTokenService;
    private final ObjectMapper objectMapper;

    public JwtAuthFilter(JwtTokenService jwtTokenService, ObjectMapper objectMapper) {
        this.jwtTokenService = jwtTokenService;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
        throws ServletException, IOException {
        String auth = request.getHeader("Authorization");
        if (auth != null && auth.startsWith("Bearer ")) {
            String token = auth.substring(7);
            try {
                Claims claims = jwtTokenService.parse(token).getPayload();
                Object uidObj = claims.get("uid");
                Long uid = uidObj == null ? null : Long.parseLong(String.valueOf(uidObj));
                String role = claims.get("role") == null ? "member" : String.valueOf(claims.get("role"));
                String email = claims.get("email") == null ? null : String.valueOf(claims.get("email"));
                if (uid != null) {
                    CurrentUser.set(uid, role, email);
                    SecurityContextHolder.getContext().setAuthentication(new JwtAuthentication(uid, role, email));
                }
            } catch (Exception ex) {
                writeUnauthorized(response, ErrorCode.AUTH_TOKEN_INVALID, "JWT 无效或已过期");
                return;
            }
        }
        try {
            chain.doFilter(request, response);
        } finally {
            CurrentUser.clear();
            SecurityContextHolder.clearContext();
        }
    }

    private void writeUnauthorized(HttpServletResponse response, ErrorCode code, String detail) throws IOException {
        response.setStatus(code.httpStatus());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(objectMapper.writeValueAsString(ApiError.of(code, detail, "/")));
    }
}
