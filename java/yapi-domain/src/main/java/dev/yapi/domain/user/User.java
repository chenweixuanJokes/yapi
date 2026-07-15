package dev.yapi.domain.user;

import java.time.Instant;

/**
 * 用户实体（领域层值对象）。
 *
 * <p>对应原 Mongoose {@code user} schema：
 * <ul>
 *   <li>{@code username/password/email/passsalt/study/role/add_time/up_time/type}</li>
 *   <li>{@code type} ∈ {site, third}（site: 网站注册；third: 第三方登录）</li>
 * </ul>
 */
public record User(
    Long id,
    String username,
    String password,    // 已 BCrypt hash
    String email,
    String passsalt,    // 保留字段（兼容历史）— Java 版用 BCrypt 不再依赖此字段，但实体保留
    boolean study,
    String role,        // admin / member / owner（owner 用于 group/project 成员角色）
    String type,        // site / third
    Instant addTime,
    Instant upTime
) {

    public boolean isAdmin() {
        return "admin".equalsIgnoreCase(role);
    }
}
