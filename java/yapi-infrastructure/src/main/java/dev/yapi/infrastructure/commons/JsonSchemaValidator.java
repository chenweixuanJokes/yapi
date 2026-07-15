package dev.yapi.infrastructure.commons;

import com.fasterxml.jackson.databind.JsonNode;
import com.networknt.schema.JsonSchema;
import com.networknt.schema.JsonSchemaFactory;
import com.networknt.schema.SpecVersion;
import com.networknt.schema.ValidationMessage;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Set;

/**
 * JSON Schema 校验器，对应原 {@code common/utils.js::schemaValidator}。
 *
 * <p>原 JS 用 Ajv + draft-04 meta；Java 端用 networknt {@code json-schema-validator}，
 * 同样支持 draft-04（通过 {@code SpecVersion.VersionFlag.V4}）。
 *
 * <p>返回 {@code Result(valid, message)}，与原 JS 形态一致。
 */
public final class JsonSchemaValidator {

    private JsonSchemaValidator() {}

    public record Result(boolean valid, String message) {}

    private static final JsonSchemaFactory FACTORY_V4 = JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V4);

    public static Result validate(JsonNode schema, JsonNode params) {
        if (schema == null || schema.isNull() || schema.size() == 0) {
            return new Result(true, "");
        }
        try {
            JsonSchema s = FACTORY_V4.getSchema(schema);
            Set<ValidationMessage> errors = s.validate(params);
            if (errors.isEmpty()) {
                return new Result(true, "");
            }
            StringBuilder sb = new StringBuilder();
            for (ValidationMessage msg : errors) {
                if (sb.length() > 0) {
                    sb.append("\n");
                }
                sb.append(msg.getMessage());
            }
            return new Result(false, sb.toString());
        } catch (Exception e) {
            return new Result(false, e.getMessage());
        }
    }

    /** 收集错误码列表（测试辅助）。 */
    public static Collection<String> collectErrorCodes(JsonNode schema, JsonNode params) {
        try {
            JsonSchema s = FACTORY_V4.getSchema(schema);
            Set<ValidationMessage> errors = s.validate(params);
            Collection<String> codes = new ArrayList<>(errors.size());
            for (ValidationMessage m : errors) {
                codes.add(m.getCode() + " @ " + m.getInstanceLocation());
            }
            return codes;
        } catch (Exception e) {
            return java.util.List.of("exception:" + e.getMessage());
        }
    }
}

