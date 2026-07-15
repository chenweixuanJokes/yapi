package dev.yapi.domain.token;

/** 项目开放接口 token。 */
public record Token(
    Long id,
    Long projectId,
    String token
) {}
