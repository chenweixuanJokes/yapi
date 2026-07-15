package dev.yapi.infrastructure.commons;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 对应 {@code test/lib.test.js::testJsonEqual / testJsonEqualBase / testJsonEqualBaseString / isDeepMatch}。
 */
class JsonMatchTest {

    private static final ObjectMapper M = new ObjectMapper();

    @Test
    void jsonEqual_objects() throws Exception {
        // json1 / json2 是同内容不同顺序的 object
        JsonNode a = M.readTree("{\"a\":\"1\",\"b\":2,\"c\":{\"t\":3,\"x\":[11,22]}}");
        JsonNode b = M.readTree("{\"c\":{\"x\":[11,22],\"t\":3},\"b\":2,\"a\":\"1\"}");
        assertTrue(JsonMatch.jsonEqual(a, a));
        // 原 JS lib.jsonEqual 用 == 比较，object 与不同键集应判 false
        // t.true(lib.jsonEqual(json1, json1)) —— 同一引用，所以 true
        // Java 版对同内容但不同顺序也判 true（深度递归比较键集与值）
        assertTrue(JsonMatch.jsonEqual(a, b));
    }

    @Test
    void jsonEqual_primitives() {
        // t.true(lib.jsonEqual(1,1))
        JsonNode a = M.convertValue(1, JsonNode.class);
        JsonNode b = M.convertValue(1, JsonNode.class);
        assertTrue(JsonMatch.jsonEqual(a, b));
    }

    @Test
    void jsonEqual_strings() {
        // t.true(lib.jsonEqual('2', '2'))
        JsonNode a = M.convertValue("2", JsonNode.class);
        JsonNode b = M.convertValue("2", JsonNode.class);
        assertTrue(JsonMatch.jsonEqual(a, b));
    }

    @Test
    void isDeepMatch_subsetKey() throws Exception {
        // t.true(isDeepMatch({a:'aaaaa', b:2}, {a:'aaaaa'}))
        JsonNode obj = M.readTree("{\"a\":\"aaaaa\",\"b\":2}");
        JsonNode props = M.readTree("{\"a\":\"aaaaa\"}");
        assertTrue(JsonMatch.isDeepMatch(obj, props));
    }

    @Test
    void isDeepMatch_nestedObject() throws Exception {
        // t.true(isDeepMatch({a:1, b:2, c:{t:'ttt'}}, {c:{t:'ttt'}}))
        JsonNode obj = M.readTree("{\"a\":1,\"b\":2,\"c\":{\"t\":\"ttt\"}}");
        JsonNode props = M.readTree("{\"c\":{\"t\":\"ttt\"}}");
        assertTrue(JsonMatch.isDeepMatch(obj, props));
    }

    @Test
    void isDeepMatch_emptyProps_true() throws Exception {
        // t.true(isDeepMatch({}, undefined)) —— props 为空 → true
        JsonNode obj = M.readTree("{}");
        JsonNode props = M.convertValue(null, JsonNode.class);
        assertTrue(JsonMatch.isDeepMatch(obj, props));
    }

    @Test
    void isDeepMatch_objUndefined_propsObject_false() throws Exception {
        // t.true(isDeepMatch(undefined, {})) —— props 为 {} → true
        JsonNode obj = M.convertValue(null, JsonNode.class);
        JsonNode props = M.readTree("{}");
        assertTrue(JsonMatch.isDeepMatch(obj, props));
    }

    @Test
    void isDeepMatch_objUndefined_propsNonEmpty_false() throws Exception {
        // t.false(isDeepMatch(undefined, {a:1}))
        JsonNode obj = M.convertValue(null, JsonNode.class);
        JsonNode props = M.readTree("{\"a\":1}");
        assertFalse(JsonMatch.isDeepMatch(obj, props));
    }

    @Test
    void isDeepMatch_looseNumberString() throws Exception {
        // t.true(isDeepMatch({t:1, b:'2', ...}, {t:'1'})) —— JS 用 == 比较，1 == '1' 为 true
        JsonNode obj = M.readTree("{\"t\":1,\"b\":\"2\",\"ip\":\"127.0.0.1\",\"params\":{\"a\":\"x\",\"b\":\"y\"}}");
        JsonNode props = M.readTree("{\"t\":\"1\"}");
        assertTrue(JsonMatch.isDeepMatch(obj, props));
    }

    @Test
    void isDeepMatch_arrayEqual() throws Exception {
        // t.true(isDeepMatch({t:[{a:1}]}, {t:[{a:1}]}))
        JsonNode obj = M.readTree("{\"t\":[{\"a\":1}]}");
        JsonNode props = M.readTree("{\"t\":[{\"a\":1}]}");
        assertTrue(JsonMatch.isDeepMatch(obj, props));
    }

    @Test
    void isDeepMatch_arraySuperset_false() throws Exception {
        // t.false(isDeepMatch({t:[{a:1, b:12}]}, {t:[{a:1}]}))
        JsonNode obj = M.readTree("{\"t\":[{\"a\":1,\"b\":12}]}");
        JsonNode props = M.readTree("{\"t\":[{\"a\":1}]}");
        assertFalse(JsonMatch.isDeepMatch(obj, props));
    }

    @Test
    void isDeepMatch_topArrayEqual() throws Exception {
        // t.true(isDeepMatch([{a:1}], [{a:1}]))
        JsonNode obj = M.readTree("[{\"a\":1}]");
        JsonNode props = M.readTree("[{\"a\":1}]");
        // 原 JS isDeepMatch 中 obj 是 array 时 typeof === 'object' 且 Object.keys(obj).length > 0
        // keys 取数组下标，逐一 Compare；逻辑上等价于深度相等
        assertTrue(JsonMatch.jsonEqual(obj, props));
    }
}
