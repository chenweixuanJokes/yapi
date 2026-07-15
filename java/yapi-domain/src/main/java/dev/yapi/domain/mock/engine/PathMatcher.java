package dev.yapi.domain.mock.engine;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 动态路由匹配，对应原 {@code server/middleware/mockServer.js::matchApi}。
 *
 * <p>语义：
 * <ul>
 *   <li>把 {@code apiPath} 与 {@code apiRule} 都按 {@code /} 切分；段数不等直接 false</li>
 *   <li>对每一段：
 *     <ol>
 *       <li>rule 段是 {@code {xxx}}（长度&gt;2，首字符 {@code {}，末字符 {@code }}）：
 *           pathParams[xxx] = path 段</li>
 *       <li>rule 段以 {@code :} 开头：pathParams[seg.substring(1)] = path 段</li>
 *       <li>rule 段同时包含 {@code {} 和 {@code }}（混合形式）：
 *           把每个 {@code {xxx}} 改写为 {@code ([^\/\s]+)} 拼成正则，用此正则匹配 path 段；
 *           不匹配 → 返回 false；匹配则把每个捕获组按出现顺序赋给 pathParams</li>
 *       <li>否则：必须字面相等，相等则 {@code __weight++}，否则 false</li>
 *     </ol>
 *   </li>
 * </ul>
 *
 * <p>返回 null 表示不匹配；返回的 Map 中包含 {@code __weight}（字面相等段数，越大优先级越高），
 * 调用方比较权重后选出最佳接口（与原 mockServer 行为一致）。
 */
public final class PathMatcher {

    /** 内置权重 key，与原 JS {@code __weight} 一致。 */
    public static final String WEIGHT_KEY = "__weight";

    private static final Pattern BRACE_FULL = Pattern.compile("^\\{(.+)\\}$");
    private static final Pattern BRACE_INNER = Pattern.compile("\\{(.+?)\\}");
    private static final Pattern BRACE_GROUP = Pattern.compile("\\{(.+?)\\}");

    private PathMatcher() {}

    /**
     * 匹配 apiPath 与 apiRule。
     *
     * @return null 表示不匹配；否则返回 pathParams（含 {@code __weight}）
     */
    public static Map<String, Object> matchApi(String apiPath, String apiRule) {
        if (apiPath == null || apiRule == null) {
            return null;
        }
        String[] ruleSegs = splitPath(apiRule);
        String[] pathSegs = splitPath(apiPath);

        if (pathSegs.length != ruleSegs.length) {
            return null;
        }

        Map<String, Object> pathParams = new LinkedHashMap<>();
        int weight = 0;

        for (int i = 0; i < ruleSegs.length; i++) {
            String ruleSeg = ruleSegs[i];
            String pathSeg = pathSegs[i];

            if (ruleSeg.isEmpty()) {
                // 原 JS continue；保留对齐
                continue;
            }

            // {xxx} 整段
            Matcher full = BRACE_FULL.matcher(ruleSeg);
            if (full.matches() && ruleSeg.length() > 2) {
                pathParams.put(full.group(1), pathSeg);
                continue;
            }
            // :xxx
            if (ruleSeg.charAt(0) == ':') {
                pathParams.put(ruleSeg.substring(1), pathSeg);
                continue;
            }
            // 混合 {xxx} 嵌入字面量（length>2 且包含 { 和 }）
            if (ruleSeg.length() > 2 && ruleSeg.indexOf('{') >= 0 && ruleSeg.indexOf('}') >= 0) {
                // 构造正则
                StringBuilder regex = new StringBuilder();
                java.util.List<String> names = new java.util.ArrayList<>();
                Matcher m = BRACE_INNER.matcher(ruleSeg);
                int last = 0;
                while (m.find()) {
                    regex.append(Pattern.quote(ruleSeg.substring(last, m.start())));
                    regex.append("([^\\\\/\\s]+)");
                    names.add(m.group(1));
                    last = m.end();
                }
                regex.append(Pattern.quote(ruleSeg.substring(last)));
                Pattern compiled;
                try {
                    compiled = Pattern.compile(regex.toString());
                } catch (RuntimeException ex) {
                    return null;
                }
                Matcher pm = compiled.matcher(pathSeg);
                if (!pm.matches()) {
                    return null;
                }
                for (int k = 0; k < names.size(); k++) {
                    pathParams.put(names.get(k), pm.group(k + 1));
                }
                continue;
            }
            // 字面量
            if (!ruleSeg.equals(pathSeg)) {
                return null;
            }
            weight++;
        }

        pathParams.put(WEIGHT_KEY, weight);
        return pathParams;
    }

    private static String[] splitPath(String path) {
        // 与 JS "/a/b".split("/") === ["", "a", "b"] 一致
        if (path.isEmpty()) {
            return new String[] {""};
        }
        // String.split 默认会去尾空，需要保留：用 -1
        return path.split("/", -1);
    }
}
