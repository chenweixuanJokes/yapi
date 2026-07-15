package dev.yapi.domain.interfacecat;

import java.time.Instant;

/**
 * 接口分类。对应原 Mongoose interface_cat schema。
 */
public record InterfaceCat(
    Long id,
    String name,
    Long uid,
    Long projectId,
    String desc,
    Integer index,
    Instant addTime,
    Instant upTime
) {}
