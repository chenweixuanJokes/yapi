package dev.yapi.domain.mock.engine;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 对应 {@code test/mock-extra.test.js} —— 保留 6 个子断言对照。
 */
class MockExtraRendererTest {

    private static final ObjectMapper M = new ObjectMapper();

    @Test
    void scalarStringReturnsAsIs() throws Exception {
        // let data = '@string ${body.a}';
        // t.is(mockExtra(data), '@string ${body.a}');
        JsonNode data = M.readTree("\"@string ${body.a}\"");
        JsonNode result = MockExtraRenderer.render(data, null);
        assertEquals("@string ${body.a}", result.asText());
    }

    @Test
    void data2_placeholderBodyDot() throws Exception {
        // {a:'@string', b:{t:'${body.a}'}} + {body:{a:3}} === {a:'@string', b:{t:3}}
        JsonNode data = M.readTree("{\"a\":\"@string\",\"b\":{\"t\":\"${body.a}\"}}");
        JsonNode ctx = M.readTree("{\"body\":{\"a\":3}}");
        JsonNode result = MockExtraRenderer.render(data, ctx);
        assertEquals("@string", result.get("a").asText());
        // t:3 是 number（不是字符串 "3"）
        assertTrue(result.get("b").get("t").isInt());
        assertEquals(3, result.get("b").get("t").asInt());
    }

    @Test
    void data3_placeholderBodyRoot() throws Exception {
        // {a:'@string', b:{t:'${body}'}} + {body:{a:3, t:5}} === {a:'@string', b:{t:{a:3, t:5}}}
        JsonNode data = M.readTree("{\"a\":\"@string\",\"b\":{\"t\":\"${body}\"}}");
        JsonNode ctx = M.readTree("{\"body\":{\"a\":3,\"t\":5}}");
        JsonNode result = MockExtraRenderer.render(data, ctx);
        assertTrue(result.get("b").get("t").isObject());
        assertEquals(3, result.get("b").get("t").get("a").asInt());
        assertEquals(5, result.get("b").get("t").get("t").asInt());
    }

    @Test
    void data4_placeholderQueryArray() throws Exception {
        // {a:'@string', b:{t:'${query.arr}'}} + {query:{arr:[1,2,3]}} === {... b:{t:[1,2,3]}}
        JsonNode data = M.readTree("{\"a\":\"@string\",\"b\":{\"t\":\"${query.arr}\"}}");
        JsonNode ctx = M.readTree("{\"query\":{\"arr\":[1,2,3]}}");
        JsonNode result = MockExtraRenderer.render(data, ctx);
        assertTrue(result.get("b").get("t").isArray());
        assertEquals(3, result.get("b").get("t").size());
        assertEquals(1, result.get("b").get("t").get(0).asInt());
        assertEquals(3, result.get("b").get("t").get(2).asInt());
    }

    @Test
    void data5_arbitraryVarName() throws Exception {
        // {a:'@string', b:{t:'${ttt.arr}'}} + {ttt:{arr:[1,2,3]}} === {...}
        JsonNode data = M.readTree("{\"a\":\"@string\",\"b\":{\"t\":\"${ttt.arr}\"}}");
        JsonNode ctx = M.readTree("{\"ttt\":{\"arr\":[1,2,3]}}");
        JsonNode result = MockExtraRenderer.render(data, ctx);
        assertTrue(result.get("b").get("t").isArray());
        assertEquals(3, result.get("b").get("t").size());
    }

    @Test
    void data6_regexpFilter() throws Exception {
        // {a:'@string', b:{"ttt|regexp":'a|b'}} === {a:'@string', b:{ttt: /a|b/}}
        JsonNode data = M.readTree("{\"a\":\"@string\",\"b\":{\"ttt|regexp\":\"a|b\"}}");
        JsonNode ctx = M.readTree("{\"ttt\":{\"arr\":[1,2,3]}}");
        JsonNode result = MockExtraRenderer.render(data, ctx);
        // Java 端把 RegExp 编码为 "@regexp(<source>)" 文本节点
        assertTrue(result.get("b").has("ttt"));
        assertEquals("@regexp(a|b)", result.get("b").get("ttt").asText());
    }

    @Test
    void nullInput() {
        assertNull(MockExtraRenderer.render(null, null));
    }

    @Test
    void missingPlaceholderReturnsOriginal() throws Exception {
        JsonNode data = M.readTree("{\"x\":\"${notfound.key}\"}");
        JsonNode ctx = M.readTree("{\"body\":{\"a\":1}}");
        JsonNode result = MockExtraRenderer.render(data, ctx);
        assertEquals("${notfound.key}", result.get("x").asText());
    }
}
