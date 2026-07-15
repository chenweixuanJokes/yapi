package dev.yapi.infrastructure.commons;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 对应 {@code test/common/common.test.js::schemaValidator} 的两个 case。
 */
class JsonSchemaValidatorTest {

    private static final ObjectMapper M = new ObjectMapper();

    @Test
    void schema1_simpleObject() throws Exception {
        JsonNode schema = M.readTree(
            "{\"$schema\":\"http://json-schema.org/draft-04/schema#\",\"type\":\"object\",\"properties\":{\"errcode\":{\"type\":\"number\"},\"errmsg\":{\"type\":\"string\"},\"data\":{\"type\":\"object\",\"properties\":{}}},\"required\":[\"errcode\",\"errmsg\"]}");
        JsonNode data = M.readTree("{\"errcode\":0,\"errmsg\":\"成功！\",\"data\":{}}");
        JsonSchemaValidator.Result r = JsonSchemaValidator.validate(schema, data);
        assertTrue(r.valid(), "expected valid, got: " + r.message());
    }

    @Test
    void schema2_complexNested() throws Exception {
        JsonNode schema = M.readTree(
            "{\"type\":\"object\",\"required\":[\"id\",\"category\",\"status\"],\"properties\":{"
                + "\"id\":{\"type\":\"integer\",\"format\":\"int64\",\"minimum\":1,\"maximum\":4,\"enum\":[2,3,4],\"exclusiveMinimum\":true,\"exclusiveMaximum\":true,\"description\":\"所有功能\"},"
                + "\"category\":{\"type\":\"object\",\"properties\":{"
                +   "\"id\":{\"type\":\"integer\",\"format\":\"int64\",\"minimum\":1,\"maximum\":3,\"exclusiveMinimum\":true,\"description\":\"exclusiveMinimum\"},"
                +   "\"type\":{\"type\":\"string\",\"pattern\":\"\\\\d\",\"default\":\"12\",\"minLength\":1,\"maxLength\":2,\"description\":\"正则， 长度限制\"},"
                +   "\"name\":{\"type\":\"string\",\"enum\":[\"小明\",\"小风\"],\"description\":\"枚举\"},"
                +   "\"formate\":{\"type\":\"string\",\"format\":\"ctitle\",\"description\":\"formate\"},"
                +   "\"boolean\":{\"type\":\"boolean\"},"
                +   "\"array\":{\"type\":\"array\",\"items\":{\"type\":\"object\",\"properties\":{\"item\":{\"type\":\"boolean\"}},\"required\":[\"item\"]},\"description\":\"uniqueItems\",\"uniqueItems\":true},"
                +   "\"array2\":{\"type\":\"array\",\"items\":{\"type\":\"integer\",\"enum\":[2],\"minimum\":1,\"maximum\":2,\"description\":\"枚举和最大值最小值\"},\"minItems\":1,\"maxItems\":2,\"description\":\"最大个数和最小个数\"}"
                + "},\"xml\":{\"name\":\"Category\"},\"$$ref\":\"#/definitions/Category\",\"required\":[\"id\",\"name\",\"boolean\"]},"
                + "\"status\":{\"type\":\"number\",\"description\":\"枚举\",\"enum\":[23.9,34.9]}"
                + "},\"xml\":{\"name\":\"Pet\"},\"$$ref\":\"#/definitions/Pet\"}");
        JsonNode data = M.readTree(
            "{\"id\":2,\"category\":{\"id\":2,\"type\":\"8\",\"name\":\"小明\",\"formate\":\"任治导具\",\"boolean\":false,\"array\":[{\"item\":true},{\"item\":false}],\"array2\":[2,2]},\"status\":23.9}");
        JsonSchemaValidator.Result r = JsonSchemaValidator.validate(schema, data);
        assertTrue(r.valid(), "expected valid, got: " + r.message());
    }
}
