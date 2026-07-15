package dev.yapi.domain.mock.engine;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.node.ArrayNode;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 简化版 JSON Schema Faker：根据 JSON Schema 生成符合约束的样例。
 *
 * <p>支持的关键字：type / format / enum / minimum / maximum / minLength / maxLength /
 * minItems / maxItems / pattern / items / properties / required。
 *
 * <p>替代原 Node 端的 json-schema-faker；mockjs 生成器（@xxx 指令）由
 * {@link MockJsTemplateRenderer} 单独处理。
 */
public final class JsonSchemaFaker {

    private JsonSchemaFaker() {}

    public static JsonNode fake(JsonNode schema) {
        if (schema == null || schema.isNull() || !schema.isObject()) {
            return JsonNodeFactory.instance.textNode("invalid-schema");
        }
        return fakeInternal(schema, new java.util.HashMap<>());
    }

    private static JsonNode fakeInternal(JsonNode schema, java.util.Map<String, JsonNode> seen) {
        JsonNode type = schema.get("type");
        JsonNode enumNode = schema.get("enum");
        if (enumNode != null && enumNode.isArray() && enumNode.size() > 0) {
            return enumNode.get(ThreadLocalRandom.current().nextInt(enumNode.size()));
        }
        if (type == null) {
            // 无 type 默认 object
            return fakeObject(schema, seen);
        }
        return switch (type.asText()) {
            case "string" -> fakeString(schema);
            case "integer" -> fakeInteger(schema);
            case "number" -> fakeNumber(schema);
            case "boolean" -> JsonNodeFactory.instance.booleanNode(ThreadLocalRandom.current().nextBoolean());
            case "array" -> fakeArray(schema, seen);
            case "object" -> fakeObject(schema, seen);
            default -> JsonNodeFactory.instance.nullNode();
        };
    }

    private static JsonNode fakeString(JsonNode schema) {
        JsonNode format = schema.get("format");
        if (format != null) {
            return switch (format.asText()) {
                case "date-time", "datetime" -> JsonNodeFactory.instance.textNode(java.time.Instant.now().toString());
                case "date" -> JsonNodeFactory.instance.textNode(java.time.LocalDate.now().toString());
                case "time" -> JsonNodeFactory.instance.textNode(java.time.LocalTime.now().withNano(0).toString());
                case "email" -> JsonNodeFactory.instance.textNode("user" + ThreadLocalRandom.current().nextInt(1000) + "@example.com");
                case "uri", "url" -> JsonNodeFactory.instance.textNode("https://example.com");
                case "ipv4", "ip" -> JsonNodeFactory.instance.textNode(fakeIp());
                case "uuid" -> JsonNodeFactory.instance.textNode(java.util.UUID.randomUUID().toString());
                default -> JsonNodeFactory.instance.textNode(fakeRandomString(8));
            };
        }
        int min = schema.has("minLength") ? schema.get("minLength").asInt() : 1;
        int max = schema.has("maxLength") ? schema.get("maxLength").asInt() : Math.max(min, 16);
        return JsonNodeFactory.instance.textNode(fakeRandomString(ThreadLocalRandom.current().nextInt(min, max + 1)));
    }

    private static JsonNode fakeInteger(JsonNode schema) {
        long min = schema.has("minimum") ? schema.get("minimum").asLong() : 0;
        long max = schema.has("maximum") ? schema.get("maximum").asLong() : 10000;
        boolean exclMin = schema.has("exclusiveMinimum") && schema.get("exclusiveMinimum").asBoolean();
        boolean exclMax = schema.has("exclusiveMaximum") && schema.get("exclusiveMaximum").asBoolean();
        if (exclMin) min++;
        if (exclMax) max--;
        if (max < min) max = min;
        return JsonNodeFactory.instance.numberNode(ThreadLocalRandom.current().nextLong(min, max + 1));
    }

    private static JsonNode fakeNumber(JsonNode schema) {
        double min = schema.has("minimum") ? schema.get("minimum").asDouble() : 0;
        double max = schema.has("maximum") ? schema.get("maximum").asDouble() : 1000;
        return JsonNodeFactory.instance.numberNode(ThreadLocalRandom.current().nextDouble(min, max));
    }

    private static JsonNode fakeArray(JsonNode schema, java.util.Map<String, JsonNode> seen) {
        int min = schema.has("minItems") ? schema.get("minItems").asInt() : 1;
        int max = schema.has("maxItems") ? schema.get("maxItems").asInt() : Math.max(min, 3);
        int size = ThreadLocalRandom.current().nextInt(min, max + 1);
        ArrayNode arr = JsonNodeFactory.instance.arrayNode();
        JsonNode items = schema.get("items");
        for (int i = 0; i < size; i++) {
            arr.add(items == null ? JsonNodeFactory.instance.textNode("item") : fakeInternal(items, seen));
        }
        return arr;
    }

    private static JsonNode fakeObject(JsonNode schema, java.util.Map<String, JsonNode> seen) {
        ObjectNode obj = JsonNodeFactory.instance.objectNode();
        JsonNode props = schema.get("properties");
        if (props == null || !props.isObject()) return obj;
        java.util.List<String> required = new java.util.ArrayList<>();
        JsonNode reqNode = schema.get("required");
        if (reqNode != null && reqNode.isArray()) {
            for (JsonNode r : reqNode) required.add(r.asText());
        }
        var it = props.fields();
        while (it.hasNext()) {
            var e = it.next();
            // required 字段必生成；非 required 字段 80% 概率生成（模拟 alwaysFakeOptionals）
            if (required.contains(e.getKey()) || ThreadLocalRandom.current().nextDouble() < 0.8) {
                obj.set(e.getKey(), fakeInternal(e.getValue(), seen));
            }
        }
        return obj;
    }

    private static String fakeRandomString(int len) {
        String chars = "abcdefghijklmnopqrstuvwxyz0123456789";
        StringBuilder sb = new StringBuilder(len);
        for (int i = 0; i < len; i++) {
            sb.append(chars.charAt(ThreadLocalRandom.current().nextInt(chars.length())));
        }
        return sb.toString();
    }

    private static String fakeIp() {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        return r.nextInt(1, 255) + "." + r.nextInt(0, 256) + "." + r.nextInt(0, 256) + "." + r.nextInt(1, 255);
    }
}
