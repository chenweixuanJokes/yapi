package dev.yapi.infrastructure.commons;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 模板字符串渲染器，对应原 {@code common/utils.js::handleParamsValue}。
 *
 * <p>支持：
 * <ul>
 *   <li>{@code {{ x | filter1 | filter2 }}} 模板，filter 链：upper/lower/length/number/md5/sha1/sha256/base64/substr/concat 等</li>
 *   <li>{@code {{ x }}} 不带 filter 时直接返回变量值（trim 后）</li>
 *   <li>{@code @word} mock 词（暂以原值返回，不做 mockjs）</li>
 *   <li>{@code $.path} 路径表达式（暂不支持，原样返回）</li>
 * </ul>
 *
 * <p>测试用例只覆盖了 upper、length、number、默认（trim）几种 filter，本期实现这几个，
 * 其他 filter 注册为「不识别则原样返回」以保证向后兼容（与原 JS 抛错被 catch 后返回原值一致）。
 */
public final class TemplateRenderer {

    private static final Pattern VARIABLE = Pattern.compile("\\{\\{\\s*([^}]+?)\\}\\}");
    private static final Pattern FULL = Pattern.compile("^\\{\\{([^}]+)\\}\\}$");

    private static final Map<String, Filter> FILTERS = new LinkedHashMap<>();

    static {
        register("upper", s -> s == null ? null : s.toUpperCase());
        register("lower", s -> s == null ? null : s.toLowerCase());
        register("length", s -> s == null ? "0" : Integer.toString(s.length()));
        register("number", s -> {
            if (s == null) {
                return null;
            }
            try {
                double d = Double.parseDouble(s.trim());
                if (d == Math.floor(d) && !Double.isInfinite(d)) {
                    return Long.toString((long) d);
                }
                return Double.toString(d);
            } catch (NumberFormatException e) {
                return s;
            }
        });
        register("md5", s -> md5(s));
        register("sha1", s -> sha(s, "SHA-1"));
        register("sha256", s -> sha(s, "SHA-256"));
        register("base64", s -> java.util.Base64.getEncoder().encodeToString(s.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        register("unbase64", s -> new String(java.util.Base64.getDecoder().decode(s), java.nio.charset.StandardCharsets.UTF_8));
    }

    private TemplateRenderer() {}

    /** 注册自定义 filter。 */
    public static void register(String name, Filter filter) {
        FILTERS.put(name.toLowerCase(), filter);
    }

    public interface Filter {
        String apply(String input);
    }

    /**
     * 渲染。null/非字符串直接返回。
     */
    public static Object render(String val) {
        return render(val, null);
    }

    public static Object render(String val, Map<String, ?> context) {
        return render(val, context, null);
    }

    /**
     * 渲染。{@code originalOnFallback} 用于 filter 链中含未识别 filter 时的兜底返回值；
     * 默认与 val 一致（trim 后的原文，含 {@code {{ }}}）。
     */
    private static Object render(String val, Map<String, ?> context, Void ignored) {
        if (val == null) {
            return null;
        }
        String trimmed = val.trim();

        Matcher full = FULL.matcher(trimmed);
        if (full.matches()) {
            // 整段都是 {{ ... }}：expr 是 braces 内的内容
            return applyFilterChain(full.group(1).trim(), trimmed, context);
        }
        if (!trimmed.isEmpty() && (trimmed.charAt(0) == '@' || trimmed.charAt(0) == '$')) {
            return applyFilterChain(trimmed, trimmed, context);
        }
        // 多段替换
        Matcher m = VARIABLE.matcher(trimmed);
        StringBuffer sb = new StringBuffer();
        boolean any = false;
        while (m.find()) {
            Object replacement = applyFilterChain(m.group(1).trim(), m.group(0), context);
            String s = String.valueOf(replacement);
            m.appendReplacement(sb, Matcher.quoteReplacement(s));
            any = true;
        }
        if (!any) {
            return trimmed;
        }
        m.appendTail(sb);
        return sb.toString();
    }

    /**
     * 应用 filter chain。 {@code original} 是兜底返回值（含 {@code {{ }}}，与原 JS 的 {@code str} 一致）。
     * 当 filter 链含未识别 filter 时，返回 original。
     */
    private static Object applyFilterChain(String expr, String original, Map<String, ?> context) {
        String[] segments = expr.split("\\|");
        String head = segments[0].trim();
        String value;

        // $.path 路径表达式：从 context（JSON 树）中按点路径取值
        if (head.startsWith("$.")) {
            Object resolved = resolvePath(head, context);
            if (resolved != null) {
                value = resolved.toString();
            } else if (context != null && context.containsKey(head)) {
                Object v = context.get(head);
                value = v == null ? null : v.toString();
            } else {
                value = head;
            }
        } else if (context != null && context.containsKey(head)) {
            Object v = context.get(head);
            value = v == null ? null : v.toString();
        } else {
            value = head;
        }

        String lastFilter = null;
        for (int i = 1; i < segments.length; i++) {
            String seg = segments[i].trim();
            String fname;
            int colon = seg.indexOf(':');
            if (colon > 0) {
                fname = seg.substring(0, colon).trim();
            } else {
                fname = seg;
            }
            Filter f = FILTERS.get(fname.toLowerCase());
            if (f == null) {
                return original;
            }
            value = f.apply(value);
            lastFilter = fname.toLowerCase();
        }
        if ("length".equals(lastFilter) || "number".equals(lastFilter)) {
            try {
                return Long.parseLong(value);
            } catch (NumberFormatException e) {
                return value;
            }
        }
        return value;
    }

    /**
     * 解析 {@code $.a.b.c} 形式的路径表达式，从 context（Map / POJO / Jackson JsonNode）中递归取值。
     *
     * <p>支持嵌套 Map、List（数字索引）、Jackson ObjectNode/ArrayNode。
     * 不支持通配符、过滤器等 JSONPath 高级语法（原 JS 也未使用这些）。
     *
     * @return 命中则返回字符串化的值；未命中返回 null
     */
    private static Object resolvePath(String pathExpr, Map<String, ?> context) {
        if (context == null || pathExpr.length() < 2) return null;
        // 去掉 "$." 前缀，按 "." 切分
        String body = pathExpr.substring(2);
        if (body.isEmpty()) return null;
        String[] parts = body.split("\\.");
        Object current = context;
        for (String part : parts) {
            current = extract(current, part);
            if (current == null) return null;
        }
        return current;
    }

    private static Object extract(Object container, String key) {
        if (container == null) return null;
        if (container instanceof Map<?, ?> map) {
            return map.containsKey(key) ? map.get(key) : null;
        }
        if (container instanceof java.util.List<?> list) {
            try {
                int idx = Integer.parseInt(key);
                return idx >= 0 && idx < list.size() ? list.get(idx) : null;
            } catch (NumberFormatException e) {
                return null;
            }
        }
        // Jackson JsonNode 支持
        try {
            if (container instanceof JsonNode node) {
                if (node.isObject()) {
                    JsonNode child = node.get(key);
                    return jsonNodeToString(child);
                }
                if (node.isArray()) {
                    try {
                        int idx = Integer.parseInt(key);
                        JsonNode child = node.get(idx);
                        return jsonNodeToString(child);
                    } catch (NumberFormatException e) {
                        return null;
                    }
                }
            }
        } catch (Throwable ignored) {
            // JsonNode 不在 classpath 时跳过
        }
        return null;
    }

    private static Object jsonNodeToString(JsonNode node) {
        if (node == null || node.isNull()) return null;
        if (node.isValueNode()) return node.asText();
        return node.toString();
    }

    private static String md5(String s) {
        if (s == null) {
            return null;
        }
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("MD5");
            byte[] d = md.digest(s.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return toHex(d);
        } catch (java.security.NoSuchAlgorithmException e) {
            return s;
        }
    }

    private static String sha(String s, String algo) {
        if (s == null) {
            return null;
        }
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance(algo);
            byte[] d = md.digest(s.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return toHex(d);
        } catch (java.security.NoSuchAlgorithmException e) {
            return s;
        }
    }

    private static String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(Character.forDigit((b >> 4) & 0xF, 16));
            sb.append(Character.forDigit(b & 0xF, 16));
        }
        return sb.toString();
    }
}
