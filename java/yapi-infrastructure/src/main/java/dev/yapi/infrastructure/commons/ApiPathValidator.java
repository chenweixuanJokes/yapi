package dev.yapi.infrastructure.commons;

import java.util.regex.Pattern;

/**
 * API path 校验，对应原 {@code server/utils/commons.js::verifyPath}。
 * <p>规则：第一位必须为 {@code /}，其余字符限于 {@code [a-zA-Z0-9\-/_:.{}=]}。
 */
public final class ApiPathValidator {

    private static final Pattern VALID = Pattern.compile("^/[a-zA-Z0-9\\-/_:!\\.\\{\\}=]*$");

    private ApiPathValidator() {}

    /** 校验路径。null 或空字符串按「无 /」处理，返回 false。 */
    public static boolean verifyPath(String path) {
        if (path == null || path.isEmpty()) {
            return false;
        }
        return VALID.matcher(path).matches();
    }
}
