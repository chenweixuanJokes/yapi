package dev.yapi.infrastructure.commons;

import java.util.regex.Pattern;

/**
 * 字符串工具，对应原 {@code server/utils/commons.js} 的 trim/ltrim/rtrim。
 * <p>原行为：null/undefined 入参原样返回；其他先 {@code String(x)} 转字符串再去掉两端 \s。
 */
public final class StringUtils {

    private static final Pattern BOTH = Pattern.compile("(^\\s*)|(\\s*$)");
    private static final Pattern LEAD = Pattern.compile("(^\\s*)");
    private static final Pattern TRAIL = Pattern.compile("(\\s*$)");

    private StringUtils() {}

    /** 对应 {@code trim(str)}：去除两端空白； falsy 原样返回；其他先 toString。 */
    public static String trim(Object str) {
        if (str == null) {
            return null;
        }
        String s = str.toString();
        if (s.isEmpty()) {
            return s;
        }
        return BOTH.matcher(s).replaceAll("");
    }

    /** 对应 {@code ltrim(str)}：仅去除前导空白。 */
    public static String ltrim(Object str) {
        if (str == null) {
            return null;
        }
        String s = str.toString();
        if (s.isEmpty()) {
            return s;
        }
        return LEAD.matcher(s).replaceAll("");
    }

    /** 对应 {@code rtrim(str)}：仅去除尾部空白。 */
    public static String rtrim(Object str) {
        if (str == null) {
            return null;
        }
        String s = str.toString();
        if (s.isEmpty()) {
            return s;
        }
        return TRAIL.matcher(s).replaceAll("");
    }
}
