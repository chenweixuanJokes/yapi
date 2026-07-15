package dev.yapi.infrastructure.commons;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 解析路径中 {@code :name} 与 {@code {name}} 形式的路径参数，对应原
 * {@code server/utils/commons.js::handleVarPath}。
 * <p>语义：
 * <ul>
 *   <li>pathname 为 null/空：直接返回（Java 用 null）</li>
 *   <li>分割 {@code /} 后遍历，对每段：
 *     <ul>
 *       <li>若以 {@code :} 开头：取 {@code name = seg.substring(1)}，push 到 params（去重）</li>
 *     </ul>
 *   </li>
 *   <li>然后用 regex {@code /\{(.+?)\}/g} 找出所有 {@code {xxx}} 形式，依次 push（去重）</li>
 * </ul>
 * <p>原 JS 把 params 直接突变；Java 版以 {@code List<Param>} 入参，同样就地把新 param 追加进去。
 */
public final class PathVariableResolver {

    private static final Pattern BRACE = Pattern.compile("\\{(.+?)\\}");

    private PathVariableResolver() {}

    /** 单个路径参数项。 */
    public record Param(String name, String desc) {}

    /**
     * 就地把 pathname 中的路径参数追加到 params（去重）。
     *
     * @param pathname 路径（如 {@code /a/:id/{name}/kk}）
     * @param params   已存在的参数列表（不会被替换，只追加）
     */
    public static void handleVarPath(String pathname, List<Param> params) {
        if (params == null) {
            throw new IllegalArgumentException("params list must not be null");
        }
        if (pathname == null || pathname.isEmpty()) {
            return;
        }
        // :name 形式
        String[] segs = pathname.split("/");
        for (int i = 1; i < segs.length; i++) {
            String seg = segs[i];
            if (seg != null && !seg.isEmpty() && seg.charAt(0) == ':') {
                String name = seg.substring(1);
                insertIfAbsent(params, name);
            }
        }
        // {name} 形式（包括 :name 与 {name} 混合的复杂段）
        Matcher m = BRACE.matcher(pathname);
        while (m.find()) {
            insertIfAbsent(params, m.group(1));
        }
    }

    private static void insertIfAbsent(List<Param> params, String name) {
        for (Param p : params) {
            if (p.name().equals(name)) {
                return;
            }
        }
        params.add(new Param(name, ""));
    }

    /** 工具：从 path 中提取所有路径变量名（按出现顺序、去重）。 */
    public static List<String> extractNames(String pathname) {
        List<Param> params = new ArrayList<>();
        handleVarPath(pathname, params);
        List<String> names = new ArrayList<>(params.size());
        for (Param p : params) {
            names.add(p.name());
        }
        return names;
    }

    /** 工具：用实际值替换 path 中的 {@code :name} 与 {@code {name}} 占位。 */
    public static String render(String pathname, Map<String, String> values) {
        if (pathname == null) {
            return null;
        }
        Map<String, String> safe = values == null ? Map.of() : values;
        // 替换 {name}
        Matcher m = BRACE.matcher(pathname);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            String name = m.group(1);
            m.appendReplacement(sb, Matcher.quoteReplacement(safe.getOrDefault(name, m.group(0))));
        }
        m.appendTail(sb);
        // 替换 :name（仅整段才替换，避免误伤 /a:b=c 这种）
        String[] segs = sb.toString().split("/");
        Map<String, Integer> seen = new LinkedHashMap<>();
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < segs.length; i++) {
            if (i > 0) {
                out.append('/');
            }
            String seg = segs[i];
            if (seg != null && !seg.isEmpty() && seg.charAt(0) == ':') {
                String name = seg.substring(1);
                if (safe.containsKey(name)) {
                    out.append(safe.get(name));
                    continue;
                }
            }
            out.append(seg == null ? "" : seg);
        }
        return out.toString();
    }
}
