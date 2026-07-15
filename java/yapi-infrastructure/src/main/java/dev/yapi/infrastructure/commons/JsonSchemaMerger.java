package dev.yapi.infrastructure.commons;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.Iterator;
import java.util.Map;

/**
 * JSON Schema 合并器，对应原 {@code common/mergeJsonSchema.js}。
 *
 * <p>规则（逐字段合并 source 与 merge，merge 优先）：
 * <ul>
 *   <li>非 plain object（在 Java 里即非 ObjectNode）直接返回 merge</li>
 *   <li>结果 = source ∪ merge（merge 覆盖同 key）</li>
 *   <li>若 merge.type == "object"：result.properties = handleProperties(source.properties, merge.properties)</li>
 *   <li>若 merge.type == "array"：result.items = handleSchema(source.items, merge.items)</li>
 * </ul>
 */
public final class JsonSchemaMerger {

    private JsonSchemaMerger() {}

    public static JsonNode merge(JsonNode source, JsonNode merge) {
        return handleSchema(source, merge);
    }

    private static JsonNode handleSchema(JsonNode source, JsonNode merge) {
        if (!isObject(source)) {
            return merge;
        }
        if (!isObject(merge)) {
            return merge;
        }
        ObjectNode result = JsonNodeFactory.instance.objectNode();
        // Object.assign(result, source, merge)
        result.setAll((ObjectNode) source);
        result.setAll((ObjectNode) merge);

        String type = result.has("type") ? result.get("type").asText() : null;
        if ("object".equals(type)) {
            result.set("properties", handleProperties(
                source.has("properties") ? source.get("properties") : null,
                merge.has("properties") ? merge.get("properties") : null));
        } else if ("array".equals(type)) {
            result.set("items", handleSchema(
                source.has("items") ? source.get("items") : null,
                merge.has("items") ? merge.get("items") : null));
        }
        return result;
    }

    private static JsonNode handleProperties(JsonNode sourceProperties, JsonNode mergeProperties) {
        if (!isObject(mergeProperties)) {
            return mergeProperties;
        }
        if (!isObject(sourceProperties)) {
            return mergeProperties;
        }
        ObjectNode result = JsonNodeFactory.instance.objectNode();
        // 遍历 mergeProperties，对每个 key 做 handleSchema(source[key], merge[key])
        ObjectNode mergeObj = (ObjectNode) mergeProperties;
        ObjectNode sourceObj = (ObjectNode) sourceProperties;
        Iterator<Map.Entry<String, JsonNode>> it = mergeObj.fields();
        while (it.hasNext()) {
            Map.Entry<String, JsonNode> e = it.next();
            JsonNode src = sourceObj.has(e.getKey()) ? sourceObj.get(e.getKey()) : null;
            result.set(e.getKey(), handleSchema(src, e.getValue()));
        }
        return result;
    }

    private static boolean isObject(JsonNode node) {
        return node != null && node.isObject();
    }
}
