package dev.yapi.domain.user;

/**
 * 用户头像（base64 编码）。
 */
public record Avatar(
    Long id,
    Long uid,
    String basecode,
    String type  // image/png 等
) {}
