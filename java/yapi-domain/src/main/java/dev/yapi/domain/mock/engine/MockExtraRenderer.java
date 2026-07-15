package dev.yapi.domain.mock.engine;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.node.TextNode;

import java.util.Iterator;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Mock 占位符渲染器，对应原 {@code common/mock-extra.js}。
 *
 * <p>规则：
 * <ul>
 *   <li>仅在 JSON 对象/数组里递归；标量（含字符串）原样返回</li>
 *   <li>对字符串值，先匹配 {@code $\{([a-zA-Z]+)\.?([a-zA-Z0-9_.]*)\}} (i)</li>
 *   <li>若 placeholder 是整个字符串：用上下文里的原始值替换（number/object/array 都保留类型）</li>
 *   <li>若 placeholder 是部分子串：用值的字符串表示替换</li>
 *   <li>按 {@code .} 分段，从 context 取值；任一段不存在 → 原样返回</li>
 *   <li>key 形如 {@code xxx|regexp} 时，把值转为正则标记，key 改为 {@code xxx}</li>
 * </ul>
 */
public final class MockExtraRenderer {

    private static final Pattern STR_REGEX = Pattern.compile("\\$\\{([a-zA-Z]+)\\.?([a-zA-Z0-9_.]*)}", Pattern.CASE_INSENSITIVE);
    private static final Pattern STR_REGEX_FULL = Pattern.compile("^\\$\\{([a-zA-Z]+)\\.?([a-zA-Z0-9_.]*)}$", Pattern.CASE_INSENSITIVE);

    private static final String MOCK_SPLIT = "|";

    private MockExtraRenderer() {}

    public static JsonNode render(JsonNode mockJSON, JsonNode context) {
        if (mockJSON == null) {
            return null;
        }
        if (mockJSON.isObject() || mockJSON.isArray()) {
            return parse(mockJSON, context);
        }
        return mockJSON;
    }

    private static JsonNode parse(JsonNode p, JsonNode context) {
        if (p.isArray()) {
            ArrayNode arr = JsonNodeFactory.instance.arrayNode();
            for (JsonNode el : p) {
                arr.add(parseScalarOrRecurse(el, context));
            }
            return arr;
        }
        ObjectNode obj = JsonNodeFactory.instance.objectNode();
        Iterator<Map.Entry<String, JsonNode>> it = p.fields();
        while (it.hasNext()) {
            Map.Entry<String, JsonNode> e = it.next();
            String key = e.getKey();
            JsonNode val = e.getValue();

            if (val != null && val.isObject()) {
                obj.set(key, parse(val, context));
            } else if (val != null && val.isTextual()) {
                JsonNode replaced = handleStr(val.asText(), context);
                String[] filters = key.split("\\" + MOCK_SPLIT, -1);
                if (filters.length > 1) {
                    boolean handled = false;
                    for (int fIdx = 1; fIdx < filters.length; fIdx++) {
                        String fname = filters[fIdx].trim().toLowerCase();
                        if ("regexp".equals(fname)) {
                            // 新 key：剔除 regexp 段
                            StringBuilder newKey = new StringBuilder();
                            for (int nf = 0; nf < filters.length; nf++) {
                                if (filters[nf].trim().equalsIgnoreCase("regexp")) {
                                    continue;
                                }
                                if (newKey.length() > 0) {
                                    newKey.append(MOCK_SPLIT);
                                }
                                newKey.append(filters[nf]);
                            }
                            // 原 JS 把 RegExp 对象赋给新 key；Java 无对应类型，存为 "@regexp(...)" 标记
                            String patternSource = val.asText();
                            obj.remove(key);
                            obj.set(newKey.toString(), JsonNodeFactory.instance.textNode("@regexp(" + patternSource + ")"));
                            handled = true;
                            break;
                        }
                    }
                    if (!handled) {
                        obj.set(key, replaced);
                    }
                } else {
                    obj.set(key, replaced);
                }
            } else {
                obj.set(key, val);
            }
        }
        return obj;
    }

    private static JsonNode parseScalarOrRecurse(JsonNode node, JsonNode context) {
        if (node == null) {
            return null;
        }
        if (node.isObject() || node.isArray()) {
            return parse(node, context);
        }
        if (node.isTextual()) {
            return handleStr(node.asText(), context);
        }
        return node;
    }

    /**
     * 处理单个字符串值。
     * 若 placeholder 占整个字符串：返回原始 JsonNode（保留 number/object/array 类型）；
     * 否则返回 TextNode（把 placeholder 子串替换为值的文本表示）。
     */
    static JsonNode handleStr(String str, JsonNode context) {
        if (str == null) {
            return null;
        }
        if (str.indexOf('{') < 0 || str.indexOf('}') < 0 || str.indexOf('$') < 0) {
            return JsonNodeFactory.instance.textNode(str);
        }

        Matcher full = STR_REGEX_FULL.matcher(str);
        if (full.matches()) {
            JsonNode resolved = resolve(full.group(1), full.group(2), context);
            if (resolved == null) {
                return JsonNodeFactory.instance.textNode(str);
            }
            return resolved;
        }

        Matcher m = STR_REGEX.matcher(str);
        StringBuffer sb = new StringBuffer();
        int lastEnd = 0;
        boolean any = false;
        while (m.find()) {
            JsonNode resolved = resolve(m.group(1), m.group(2), context);
            if (resolved == null) {
                continue;
            }
            sb.append(str, lastEnd, m.start());
            sb.append(resolved.isTextual() ? resolved.asText() : resolved.toString());
            lastEnd = m.end();
            any = true;
        }
        if (!any) {
            return JsonNodeFactory.instance.textNode(str);
        }
        sb.append(str, lastEnd, str.length());
        return JsonNodeFactory.instance.textNode(sb.toString());
    }

    private static JsonNode resolve(String g1, String g2, JsonNode context) {
        if (context == null) {
            return null;
        }
        String name = g1 + (g2 == null || g2.isEmpty() ? "" : "." + g2);
        if (name.isEmpty()) {
            return null;
        }
        String[] names = name.split("\\.");
        if (!context.has(names[0])) {
            return null;
        }
        JsonNode data = context;
        for (String n : names) {
            if (data == null || !data.has(n)) {
                return null;
            }
            data = data.get(n);
        }
        return data;
    }
}
