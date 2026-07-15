package dev.yapi.infrastructure.commons;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 对应 {@code test/common/mergeJsonSchema.test.js} —— base/object/array 三个 case。
 */
class JsonSchemaMergerTest {

    private static final ObjectMapper M = new ObjectMapper();

    @Test
    void base_string() throws Exception {
        JsonNode s1 = M.readTree("{\"type\":\"string\",\"default\":\"xxx\"}");
        JsonNode s2 = M.readTree("{\"type\":\"string\",\"format\":\"email\"}");
        JsonNode r = JsonSchemaMerger.merge(s1, s2);
        JsonNode expect = M.readTree("{\"type\":\"string\",\"default\":\"xxx\",\"format\":\"email\"}");
        assertEquals(expect, r);
    }

    @Test
    void object_fieldMerge() throws Exception {
        JsonNode s1 = M.readTree(
            "{\"type\":\"object\",\"title\":\"empty object\",\"xxx\":1,\"properties\":{\"field_1\":{\"type\":\"string\",\"format\":\"email\"}}}");
        JsonNode s2 = M.readTree(
            "{\"type\":\"object\",\"title\":\"empty object\",\"properties\":{\"field_1\":{\"type\":\"string\",\"description\":\"dd\"}}}");
        JsonNode r = JsonSchemaMerger.merge(s1, s2);
        JsonNode expect = M.readTree(
            "{\"type\":\"object\",\"title\":\"empty object\",\"xxx\":1,\"properties\":{\"field_1\":{\"type\":\"string\",\"format\":\"email\",\"description\":\"dd\"}}}");
        assertEquals(expect, r);
    }

    @Test
    void array_itemsMerge() throws Exception {
        JsonNode s1 = M.readTree(
            "{\"type\":\"object\",\"title\":\"empty object\",\"properties\":{\"field_1\":{\"type\":\"array\",\"tt\":1,\"items\":{\"type\":\"object\",\"xxx\":\"2\",\"properties\":{\"field_3\":{\"format\":\"ttt\",\"type\":\"string\"}}}}}}");
        JsonNode s2 = M.readTree(
            "{\"type\":\"object\",\"title\":\"empty object\",\"properties\":{\"field_1\":{\"type\":\"array\",\"items\":{\"type\":\"object\",\"properties\":{\"field_3\":{\"type\":\"string\",\"enum\":[1,2]}}}}}}");
        JsonNode r = JsonSchemaMerger.merge(s1, s2);
        JsonNode expect = M.readTree(
            "{\"type\":\"object\",\"title\":\"empty object\",\"properties\":{\"field_1\":{\"type\":\"array\",\"tt\":1,\"items\":{\"type\":\"object\",\"xxx\":\"2\",\"properties\":{\"field_3\":{\"format\":\"ttt\",\"type\":\"string\",\"enum\":[1,2]}}}}}}");
        assertEquals(expect, r);
    }
}
