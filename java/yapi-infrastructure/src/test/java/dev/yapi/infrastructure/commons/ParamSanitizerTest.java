package dev.yapi.infrastructure.commons;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * 对应 {@code test/server/commons.test.js::handleParams}。
 */
class ParamSanitizerTest {

    @Test
    void handleParams_stringAndNumber() {
        // 原 JS：
        //   handleParams({a:'  s k ', b:' a123456 '}, {a:'string', b:'number'})
        //   === {a:'s k', b:0}
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("a", "  s k ");
        params.put("b", " a123456 ");

        Map<String, String> keys = new LinkedHashMap<>();
        keys.put("a", "string");
        keys.put("b", "number");

        Map<String, Object> result = ParamSanitizer.handleParams(params, keys);
        assertEquals("s k", result.get("a"));
        // 'a123456' 不是合法数字（前导 a）→ parseInt NaN → 0
        assertEquals(0L, result.get("b"));
    }

    @Test
    void handleParams_nullReturnsNull() {
        assertNull(ParamSanitizer.handleParams(null, null));
    }

    @Test
    void handleParams_numberValid() {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("n", "123");
        Map<String, String> keys = new LinkedHashMap<>();
        keys.put("n", "number");
        Map<String, Object> result = ParamSanitizer.handleParams(params, keys);
        assertEquals(123L, result.get("n"));
    }
}
