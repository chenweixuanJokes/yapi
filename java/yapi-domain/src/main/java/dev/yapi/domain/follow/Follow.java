package dev.yapi.domain.follow;

/** 关注的项目。 */
public record Follow(
    Long id,
    Long uid,
    Long projectid,
    String projectname,
    String icon,
    String color
) {}
