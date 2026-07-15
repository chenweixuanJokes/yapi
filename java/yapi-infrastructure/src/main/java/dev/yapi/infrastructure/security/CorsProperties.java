package dev.yapi.infrastructure.security;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;

/**
 * CORS 白名单配置。
 *
 * <p>{@code application.yml} 中以 {@code yapi.security.cors.origins} 配置逗号分隔或 YAML 列表。
 * 默认允许本地 dev 端口（3000/4000/5173）。
 */
@Configuration
@ConfigurationProperties(prefix = "yapi.security.cors")
public class CorsProperties {

    /** 允许的 Origin 白名单。 */
    private List<String> allowedOrigins = new ArrayList<>();

    public List<String> getAllowedOrigins() {
        return allowedOrigins;
    }

    public void setAllowedOrigins(List<String> allowedOrigins) {
        this.allowedOrigins = allowedOrigins;
    }
}
