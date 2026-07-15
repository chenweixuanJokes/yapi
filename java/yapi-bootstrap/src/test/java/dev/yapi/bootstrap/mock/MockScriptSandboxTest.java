package dev.yapi.bootstrap.mock;

import dev.yapi.application.mock.MockScriptSandbox;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * GraalVM 沙箱单元测试。
 *
 * <p>GraalVM polyglot SDK 在 classpath 时，脚本可执行修改 mockJson/httpCode 等；
 * 不可用时安全降级（直接返回原 context）。
 */
class MockScriptSandboxTest {

    @Test
    void script_can_modify_mockJson_when_polyglot_available() {
        MockScriptSandbox sandbox = new MockScriptSandbox(true, 3000);
        Map<String, Object> ctx = new HashMap<>();
        ctx.put("mockJson", Map.of("foo", "bar"));
        ctx.put("httpCode", 200);

        Map<String, Object> result = sandbox.execute("mockJson = { baz: 'qux' }; httpCode = 201;", ctx);

        // GraalVM 可用时：mockJson 被脚本改写
        if (sandbox.isAvailable()) {
            Object mockJson = result.get("mockJson");
            assertNotNull(mockJson, "脚本应能改写 mockJson");
            assertTrue(mockJson instanceof Map, "mockJson 应为 Map");
            assertFalse(((Map<?, ?>) mockJson).containsKey("foo"), "原 foo 应被覆盖");
            assertEquals("qux", ((Map<?, ?>) mockJson).get("baz"));
            assertEquals(201, ((Number) result.get("httpCode")).intValue());
        } else {
            // GraalVM 不可用时：原 context 保持
            assertEquals("bar", ((Map<?, ?>) result.get("mockJson")).get("foo"));
            assertEquals(200, result.get("httpCode"));
        }
    }

    @Test
    void empty_script_returns_context_unchanged() {
        MockScriptSandbox sandbox = new MockScriptSandbox(true, 3000);
        Map<String, Object> ctx = new HashMap<>();
        ctx.put("httpCode", 200);
        Map<String, Object> result = sandbox.execute("", ctx);
        assertEquals(200, result.get("httpCode"));
    }

    @Test
    void null_script_returns_context_unchanged() {
        MockScriptSandbox sandbox = new MockScriptSandbox(true, 3000);
        Map<String, Object> ctx = new HashMap<>();
        ctx.put("httpCode", 200);
        Map<String, Object> result = sandbox.execute(null, ctx);
        assertEquals(200, result.get("httpCode"));
    }

    @Test
    void disabled_sandbox_returns_context_unchanged() {
        MockScriptSandbox sandbox = new MockScriptSandbox(false, 3000);
        Map<String, Object> ctx = new HashMap<>();
        ctx.put("httpCode", 200);
        Map<String, Object> result = sandbox.execute("anything", ctx);
        assertEquals(200, result.get("httpCode"));
    }

    @Test
    void script_runtime_error_fails_safe() {
        MockScriptSandbox sandbox = new MockScriptSandbox(true, 3000);
        Map<String, Object> ctx = new HashMap<>();
        ctx.put("httpCode", 200);
        // 故意抛错的脚本
        Map<String, Object> result = sandbox.execute("throw new Error('boom');", ctx);
        // 失败时返回原 context，不向外抛
        assertEquals(200, result.get("httpCode"));
    }
}
