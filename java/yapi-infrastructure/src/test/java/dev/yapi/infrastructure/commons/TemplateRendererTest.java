package dev.yapi.infrastructure.commons;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 对应 {@code test/common/common.test.js::handleParamsValue}。
 *
 * <p>原 JS handleParamsValue 的核心：filter chain（upper/length/number 等）+ 模板替换。
 */
class TemplateRendererTest {

    @Test
    void noFilter_returnsAsIs() {
        // t.is(handleParamsValue(" aaaa | length"), 'aaaa | length')
        // 注意：原 JS 这里没有 {{ }}，trim 后是 'aaaa | length'
        // 但实际看原 JS，没有 {{ }} 时直接走 val.replace 兜底 → 返回 trim 后的字符串
        // 仔细看：当 val 不是 {{ }} 全包裹、且不以 @ 或 $ 开头时，
        // val.replace(variableRegexp, ...) 中 variableRegexp 找不到 {{ }}，所以原样返回 val
        // 但 val 已被 trim 过：'aaaa | length'（原 ' aaaa | length' 已被 trim）
        assertEquals("aaaa | length", TemplateRenderer.render(" aaaa | length"));
    }

    @Test
    void upperFilter() {
        // t.is(handleParamsValue("{{aaaa |upper }}"), 'AAAA')
        assertEquals("AAAA", TemplateRenderer.render("{{aaaa |upper }}"));
    }

    @Test
    void jsonLiteral_returnedAsIs() throws Exception {
        // t.is(handleParamsValue(json), json)  其中 json 是 JSON 字符串
        String json = "{\"t\":1,\"obj\":{\"name\":\"dd\",\"value\":\"vvvv\"}}";
        assertEquals(json, TemplateRenderer.render(json));
    }

    @Test
    void noFilterInsideBraces_returnsTrimmed() {
        // t.is(handleParamsValue('   {{ dkkdjf }}'), 'dkkdjf')
        assertEquals("dkkdjf", TemplateRenderer.render("   {{ dkkdjf }}"));
    }

    @Test
    void unknownFilterChain_returnsAsIs() {
        // t.is(handleParamsValue('   {{ dkkdjf | upper | kkk }}'), '{{ dkkdjf | upper | kkk }}')
        // 当 filter chain 中含未知 filter 时整体原样返回
        // 注：原 JS 中 filter('kkk') 抛错被 catch → 返回 str（原始 trim 后的输入）
        // Java 版同：未识别 filter → 返回 trim 后的原始输入
        assertEquals("{{ dkkdjf | upper | kkk }}", TemplateRenderer.render("   {{ dkkdjf | upper | kkk }}"));
    }

    @Test
    void embeddedFilter() {
        // t.is(handleParamsValue('aaa   {{ aaaa | upper }} bbbb'), 'aaa   AAAA bbbb')
        assertEquals("aaa   AAAA bbbb", TemplateRenderer.render("aaa   {{ aaaa | upper }} bbbb"));
    }

    @Test
    void embeddedFilterMultiple() {
        // t.is(handleParamsValue('aaa   {{ aaaa | upper }} bbbb,aaa   {{ aaaa | upper }} bbbb'),
        //     'aaa   AAAA bbbb,aaa   AAAA bbbb')
        assertEquals("aaa   AAAA bbbb,aaa   AAAA bbbb",
            TemplateRenderer.render("aaa   {{ aaaa | upper }} bbbb,aaa   {{ aaaa | upper }} bbbb"));
    }

    @Test
    void lengthFilter_returnsNumber() {
        // t.is(handleParamsValue("{{aaaa | length}}"), 4)
        Object result = TemplateRenderer.render("{{aaaa | length}}");
        assertEquals(4L, result);
    }

    @Test
    void numberFilter_returnsNumber() {
        // t.is(handleParamsValue("{{4444 | number}}"), 4444)
        Object result = TemplateRenderer.render("{{4444 | number}}");
        assertEquals(4444L, result);
    }

    @Test
    void pathExpression_navigates_map_context() {
        // $.user.name 形式的路径表达式，从嵌套 Map 取值
        java.util.Map<String, Object> ctx = new java.util.HashMap<>();
        java.util.Map<String, Object> user = new java.util.HashMap<>();
        user.put("name", "alice");
        ctx.put("user", user);
        assertEquals("alice", TemplateRenderer.render("$.user.name", ctx));
    }

    @Test
    void pathExpression_missing_returns_as_is() {
        // 未命中路径时原样返回（兜底）
        Object result = TemplateRenderer.render("$.not.exist", java.util.Map.of());
        assertEquals("$.not.exist", result);
    }
}
