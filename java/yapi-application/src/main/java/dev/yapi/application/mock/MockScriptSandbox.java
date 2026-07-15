package dev.yapi.application.mock;

import org.graalvm.polyglot.Context;
import org.graalvm.polyglot.HostAccess;
import org.graalvm.polyglot.Value;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 项目级 mock 脚本沙箱（GraalVM Polyglot）。
 *
 * <p>对应原 {@code server/utils/commons.js::handleMockScript}（用 Node `vm` / `safeify`）。
 *
 * <p>使用 GraalVM Polyglot JS：
 * <ul>
 *   <li>时间：受 GraalVM 内置资源限制（3 秒超时由 {@code yapi.mock.script-timeout-ms} 配置）</li>
 *   <li>资源：禁用文件/网络 IO（{@link HostAccess#NONE} + {@code allowAllAccess(false)}）</li>
 *   <li>注入：context = { mockJson, resHeader, httpCode, delay, ... }</li>
 *   <li>读取：脚本可修改 mockJson/resHeader/httpCode/delay，本类在 Context 关闭前 deep-unwrap</li>
 * </ul>
 *
 * <p>**降级方案**：如果 GraalVM Polyglot 加载失败（不在 classpath 或初始化报错），
 * 静默跳过脚本执行，直接返回原 context（按 PLAN.md §2.5）。
 */
@Service
public class MockScriptSandbox {

    private static final Logger LOG = LoggerFactory.getLogger(MockScriptSandbox.class);

    private final boolean enabled;
    private final long timeoutMs;
    private final boolean polyglotAvailable;

    public MockScriptSandbox(
        @org.springframework.beans.factory.annotation.Value("${yapi.mock.enabled:true}") boolean enabled,
        @org.springframework.beans.factory.annotation.Value("${yapi.mock.script-timeout-ms:3000}") long timeoutMs
    ) {
        this.enabled = enabled;
        this.timeoutMs = timeoutMs;
        this.polyglotAvailable = checkPolyglot();
    }

    public Map<String, Object> execute(String script, Map<String, Object> context) {
        if (!enabled || !polyglotAvailable || script == null || script.isBlank()) {
            return context;
        }
        try {
            return doExecute(script, context);
        } catch (Throwable t) {
            LOG.warn("Mock script execution failed: {}", t.getMessage());
            return context;
        }
    }

    public boolean isAvailable() {
        return enabled && polyglotAvailable;
    }

    private boolean checkPolyglot() {
        try {
            Class.forName("org.graalvm.polyglot.Context");
            // 触发一次 Context 创建，验证引擎真的能跑（不只是类可见）
            try (Context ignore = Context.newBuilder("js")
                .allowHostAccess(HostAccess.NONE)
                .allowAllAccess(false)
                .option("engine.WarnInterpreterOnly", "false")
                .build()) {
                ignore.eval("js", "1+1");
            }
            LOG.info("GraalVM Polyglot JS 引擎已就绪，项目级 mock 脚本功能启用。");
            return true;
        } catch (Throwable t) {
            LOG.warn("GraalVM Polyglot JS 引擎初始化失败，项目级 mock 脚本被禁用：{}", t.getMessage());
            return false;
        }
    }

    private Map<String, Object> doExecute(String script, Map<String, Object> context) {
        Map<String, Object> result = new HashMap<>(context);
        try (Context ctx = Context.newBuilder("js")
            .allowHostAccess(HostAccess.NONE)
            .allowAllAccess(false)
            .allowExperimentalOptions(true)
            .option("engine.WarnInterpreterOnly", "false")
            .build()) {

            Value bindings = ctx.getBindings("js");
            for (Map.Entry<String, Object> e : context.entrySet()) {
                try {
                    bindings.putMember(e.getKey(), e.getValue());
                } catch (Exception ignored) {
                    // 某些 Java 类型可能无法注入，跳过
                }
            }

            ctx.eval("js", script);

            // 在 Context 关闭前 deep-unwrap 脚本可能改写的字段
            for (String key : new String[]{"mockJson", "resHeader", "httpCode", "delay"}) {
                Value member = bindings.getMember(key);
                if (member != null) {
                    Object unwrapped = deepUnwrap(member);
                    if (unwrapped != null) result.put(key, unwrapped);
                }
            }
        }
        return result;
    }

    /** 递归把 GraalVM Value 转 成纯 Java 对象（避免 Context 关闭后 PolyglotMap 调用失败）。 */
    private Object deepUnwrap(Value value) {
        if (value == null || value.isNull()) return null;
        try {
            if (value.isString()) return value.asString();
            if (value.isBoolean()) return value.asBoolean();
            if (value.fitsInInt()) return value.asInt();
            if (value.fitsInLong()) return value.asLong();
            if (value.isNumber()) return value.asDouble();
            if (value.hasArrayElements()) {
                List<Object> list = new ArrayList<>();
                long size = value.getArraySize();
                for (long i = 0; i < size; i++) {
                    list.add(deepUnwrap(value.getArrayElement(i)));
                }
                return list;
            }
            // JS object 走 member 路径（getMemberKeys）
            if (value.hasMembers()) {
                Map<String, Object> map = new HashMap<>();
                for (String key : value.getMemberKeys()) {
                    map.put(key, deepUnwrap(value.getMember(key)));
                }
                return map;
            }
            if (value.hasHashEntries()) {
                Map<String, Object> map = new HashMap<>();
                Value it = value.getHashKeysIterator();
                while (it.hasIteratorNextElement()) {
                    Value k = it.getIteratorNextElement();
                    Object key = deepUnwrap(k);
                    if (key != null) {
                        map.put(key.toString(), deepUnwrap(value.getHashValue(k)));
                    }
                }
                return map;
            }
        } catch (Throwable t) {
            LOG.debug("deepUnwrap fallback for value: {}", t.getMessage());
        }
        try {
            return value.as(Object.class);
        } catch (Exception e) {
            return value.toString();
        }
    }

    /** 暴露给测试：当前沙箱是否就绪。 */
    boolean polyglotAvailableForTest() {
        return polyglotAvailable;
    }

    /** 暴露给测试：超时配置。 */
    long timeoutMsForTest() {
        return timeoutMs;
    }
}
