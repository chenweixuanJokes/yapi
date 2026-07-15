package dev.yapi.infrastructure.commons;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;

import java.util.Iterator;
import java.util.Map;

/**
 * JSON 深度比较与子集匹配，对应原 {@code common/lib.js::jsonEqual} 与 {@code isDeepMatch}。
 *
 * <p>注意：原 JS 实现里 {@code jsonEqual} 用 {@code ==}（非严格相等），因此
 * {@code jsonEqual('2', 2)} 在 JS 里为 true。Java 端这种宽松相等需显式实现。
 *
 * <p>{@code isDeepMatch(obj, properties)} 判断 obj 是否含有 properties 的所有键且值深度相等；
 * properties 为空对象/null/undefined → true（与原 JS 一致）。
 */
public final class JsonMatch {

    private JsonMatch() {}

    public static boolean jsonEqual(JsonNode a, JsonNode b) {
        return compare(a, b);
    }

    public static boolean isDeepMatch(JsonNode obj, JsonNode properties) {
        if (properties == null || !properties.isObject() || properties.size() == 0) {
            return true;
        }
        if (obj == null || !obj.isObject() || obj.size() == 0) {
            return false;
        }
        Iterator<Map.Entry<String, JsonNode>> it = properties.fields();
        while (it.hasNext()) {
            Map.Entry<String, JsonNode> e = it.next();
            if (!obj.has(e.getKey())) {
                return false;
            }
            if (!compare(obj.get(e.getKey()), e.getValue())) {
                return false;
            }
        }
        return true;
    }

    /**
     * 深度比较，对应原 {@code Compare}。
     * - 都是数组：长度相等且逐项深度相等
     * - 都是对象：键集相同且值深度相等
     * - 其他：宽松相等（数字/字符串可互换，参考原 JS 的 == 行为）
     */
    private static boolean compare(JsonNode a, JsonNode b) {
        if (a == null) {
            a = null;
        }
        boolean aObj = a != null && a.isObject();
        boolean bObj = b != null && b.isObject();
        boolean aArr = a != null && a.isArray();
        boolean bArr = b != null && b.isArray();

        if (!aObj && !bObj) {
            if (aArr && bArr) {
                return compareArray(a, b);
            }
            return looseEquals(a, b);
        }
        if (!aObj || !bObj) {
            return false;
        }
        if (a.size() != b.size()) {
            return false;
        }
        Iterator<Map.Entry<String, JsonNode>> it = a.fields();
        while (it.hasNext()) {
            Map.Entry<String, JsonNode> e = it.next();
            if (!b.has(e.getKey())) {
                return false;
            }
            if (!compare(e.getValue(), b.get(e.getKey()))) {
                return false;
            }
        }
        return true;
    }

    private static boolean compareArray(JsonNode a, JsonNode b) {
        if (a.size() != b.size()) {
            return false;
        }
        for (int i = 0; i < a.size(); i++) {
            if (!compare(a.get(i), b.get(i))) {
                return false;
            }
        }
        return true;
    }

    /**
     * 宽松相等：数字字面相等（int/long/double 互通）、字符串内容相同、布尔相同、null 处理。
     * 与原 JS 的 == 行为最接近的近似。
     */
    private static boolean looseEquals(JsonNode a, JsonNode b) {
        if (a == b) {
            return true;
        }
        if (a == null || b == null) {
            // JS 中 null == undefined → true；Java 这里认为 null 等于 null
            return a == null && b == null;
        }
        if (a.isNumber() && b.isNumber()) {
            return a.doubleValue() == b.doubleValue();
        }
        // 字符串 "2" 与数字 2：JS 里 == 为 true。Java 端尝试字符串数值化比较
        if (a.isTextual() && b.isNumber()) {
            try {
                return Double.parseDouble(a.asText()) == b.doubleValue();
            } catch (NumberFormatException e) {
                return false;
            }
        }
        if (a.isNumber() && b.isTextual()) {
            try {
                return a.doubleValue() == Double.parseDouble(b.asText());
            } catch (NumberFormatException e) {
                return false;
            }
        }
        if (a.isTextual() && b.isTextual()) {
            return a.asText().equals(b.asText());
        }
        if (a.isBoolean() && b.isBoolean()) {
            return a.asBoolean() == b.asBoolean();
        }
        // 其他 fallback：JS 中 [] == {} 之类的诡异场景此处用 toString 比较
        return a.equals(b);
    }
}
