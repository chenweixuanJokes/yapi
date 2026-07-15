package dev.yapi.infrastructure.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import dev.yapi.api.common.ApiError;
import dev.yapi.api.common.ErrorCode;
import dev.yapi.application.auth.CurrentUser;
import dev.yapi.application.auth.JwtTokenService;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

/**
 * Spring Security 配置：JWT 无状态、排除登录/注册/Mock 路径。
 */
@Configuration
public class SecurityConfig {

    private final JwtTokenService jwtTokenService;
    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
    private final CorsProperties corsProperties;

    public SecurityConfig(JwtTokenService jwtTokenService, CorsProperties corsProperties) {
        this.jwtTokenService = jwtTokenService;
        this.corsProperties = corsProperties;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(AbstractHttpConfigurer::disable)
            .cors(cors -> cors.configurationSource(corsSource()))
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .formLogin(AbstractHttpConfigurer::disable)
            .httpBasic(AbstractHttpConfigurer::disable)
            .logout(AbstractHttpConfigurer::disable)
            .anonymous(AbstractHttpConfigurer::disable)
            .authorizeHttpRequests(reg -> reg
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                .requestMatchers(
                    "/api/v1/auth/login",
                    "/api/v1/auth/register",
                    "/api/v1/auth/ldap",
                    "/api/v1/install/**",
                    "/mock/**",
                    "/ws/**",
                    "/swagger-ui/**",
                    "/swagger-ui.html",
                    "/v3/api-docs/**",
                    "/actuator/**",
                    "/error"
                ).permitAll()
                // 前端静态资源 + SPA 路由（GET 全放行，由 SpaController forward 到 index.html）
                .requestMatchers(HttpMethod.GET,
                    "/", "/index.html", "/favicon.ico",
                    "/assets/**", "/image/**", "/prd/**", "/iconfont/**", "/*.png", "/*.ico",
                    "/login", "/login/**",
                    "/group", "/group/**",
                    "/project", "/project/**",
                    "/user", "/user/**",
                    "/follow", "/follow/**",
                    "/news", "/news/**",
                    "/add-project", "/add-project/**",
                    "/interface", "/interface/**"
                ).permitAll()
                // 仅后端业务 API 需鉴权
                .requestMatchers("/api/v1/**").authenticated()
                .anyRequest().permitAll()
            )
            .exceptionHandling(eh -> eh
                .authenticationEntryPoint((req, resp, ex) ->
                    writeJson(resp, HttpServletResponse.SC_UNAUTHORIZED, ErrorCode.AUTH_REQUIRED, "请先登录"))
                .accessDeniedHandler((req, resp, ex) ->
                    writeJson(resp, HttpServletResponse.SC_FORBIDDEN, ErrorCode.AUTH_PERMISSION_DENIED, "权限不足"))
            )
            .addFilterBefore(new JwtAuthFilter(jwtTokenService, objectMapper), UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    private void writeJson(HttpServletResponse response, int status, ErrorCode code, String detail) throws java.io.IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(objectMapper.writeValueAsString(ApiError.of(code, detail, "/")));
    }

    private void writeUnauthorized(HttpServletResponse response, ErrorCode code, String detail) throws IOException {
        response.setStatus(code.httpStatus());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(objectMapper.writeValueAsString(ApiError.of(code, detail, "/")));
    }

    private CorsConfigurationSource corsSource() {
        CorsConfiguration cfg = new CorsConfiguration();
        // 白名单来自 yapi.security.cors.origins；默认本地 dev 端口
        List<String> origins = corsProperties.getAllowedOrigins();
        if (origins == null || origins.isEmpty()) {
            origins = List.of("http://localhost:3000", "http://localhost:4000", "http://localhost:5173");
        }
        cfg.setAllowedOriginPatterns(origins);
        cfg.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS", "HEAD"));
        cfg.setAllowedHeaders(List.of("*"));
        cfg.setAllowCredentials(true);
        cfg.setMaxAge(1728000L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", cfg);
        return source;
    }
}
