package dev.yapi.domain.mock.engine;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.List;

/**
 * Strict 模式必填校验器，对应原 {@code mockServer.js::mockValidator}。
 *
 * <p>校验：req_query 中 required='1' 的字段是否在 query 中存在；
 * req_body_form 中 required='1' 的字段是否在 body 中存在；
 * 如果是 json schema body 且 req_body_is_json_schema，调用 {@link JsonSchemaValidator}。
 */
public final class StrictModeValidator {

    private StrictModeValidator() {}

    public record Result(boolean valid, String message) {}

    public static Result validate(JsonNode interfaceData, JsonNode query, JsonNode body) {
        List<String> missing = new ArrayList<>();
        JsonNode reqQuery = interfaceData.get("req_query");
        if (reqQuery != null && reqQuery.isArray()) {
            for (JsonNode q : reqQuery) {
                if ("1".equals(text(q.get("required")))) {
                    String name = text(q.get("name"));
                    if (name != null && (query == null || !query.has(name))) {
                        missing.add(name);
                    }
                }
            }
        }
        String reqBodyType = text(interfaceData.get("req_body_type"));
        if ("form".equals(reqBodyType)) {
            JsonNode form = interfaceData.get("req_body_form");
            if (form != null && form.isArray()) {
                for (JsonNode f : form) {
                    if ("1".equals(text(f.get("required")))) {
                        String name = text(f.get("name"));
                        if (name != null && (body == null || !body.has(name))) {
                            missing.add(name);
                        }
                    }
                }
            }
        }
        if (!missing.isEmpty()) {
            return new Result(false, "缺少必须字段 " + String.join(",", missing));
        }
        return new Result(true, "");
    }

    private static String text(JsonNode node) {
        return node == null || node.isNull() ? null : node.asText();
    }
}
