package dev.yapi.domain.mock.engine;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 对应 {@code test/server/mockServer.test.js::matchApi} —— 保留 7 个断言对照。
 *
 * <p>原 JS {@code t.truthy(matchApi(...))} 当返回的对象（含 {@code __weight})）为 truthy；
 * {@code t.false(...)} 当返回 false。
 * Java 端用「null 表示不匹配」对齐：truthy → 非 null；false → null。
 */
class PathMatcherTest {

    @Test
    void rule1_colonSegment() {
        String rule = "/user/:username";
        // t.truthy(matchApi('/user/tom', rule))
        assertNotNull(PathMatcher.matchApi("/user/tom", rule));
        // t.truthy(matchApi('/user/111$$%#$##$#2222222222!!!!!!!', rule))
        assertNotNull(PathMatcher.matchApi("/user/111$$%#$##$#2222222222!!!!!!!", rule));
        // t.false(matchApi('/user/a/', rule))
        assertNull(PathMatcher.matchApi("/user/a/", rule));
        // t.false(matchApi('/use/a', rule))
        assertNull(PathMatcher.matchApi("/use/a", rule));
    }

    @Test
    void rule2_colonWithTail() {
        String rule = "/user/:username/kk";
        assertNotNull(PathMatcher.matchApi("/user/aa/kk", rule));
        assertNotNull(PathMatcher.matchApi("/user/!!!###kksdjfks***/kk", rule));
        assertNull(PathMatcher.matchApi("/user/aa/aa", rule));
    }

    @Test
    void rule3_multiColons() {
        String rule = "/user/:sdfsdfj/ttt/:sdkfjkj";
        assertNotNull(PathMatcher.matchApi("/user/a/ttt/b", rule));
        assertNull(PathMatcher.matchApi("/user/a/ttt2/b", rule));
    }

    @Test
    void rule4_bracesOnly() {
        String rule = "/user/{aaa}/ttt/{bbbb}";
        assertNotNull(PathMatcher.matchApi("/user/a/ttt/b", rule));
        assertNull(PathMatcher.matchApi("/user/a/ttt2/b", rule));
    }

    @Test
    void rule5_braceValuesExtracted() {
        String rule = "/user/{aaa}/ttt/{bbbb}";
        // r5 = matchApi('/user/ac/ttt/bd', rule);
        // t.deepEqual(r5, {aaa:'ac', bbbb:'bd', __weight:2});
        Map<String, Object> r5 = PathMatcher.matchApi("/user/ac/ttt/bd", rule);
        assertNotNull(r5);
        assertEquals("ac", r5.get("aaa"));
        assertEquals("bd", r5.get("bbbb"));
        assertEquals(2, r5.get(PathMatcher.WEIGHT_KEY));
    }

    @Test
    void rule6_mixedBraceAndLiteral() {
        String rule = "/user/a1={aaa}/ttt/b1={bbbb}";
        // r6 = matchApi('/user/a1=aaa/ttt/b1=111q', rule);
        // t.deepEqual(r6, {aaa:'aaa', bbbb:'111q', __weight:2});
        Map<String, Object> r6 = PathMatcher.matchApi("/user/a1=aaa/ttt/b1=111q", rule);
        assertNotNull(r6);
        assertEquals("aaa", r6.get("aaa"));
        assertEquals("111q", r6.get("bbbb"));
        assertEquals(2, r6.get(PathMatcher.WEIGHT_KEY));
    }

    @Test
    void rule7_mixedBraceAndLongLiteral() {
        String rule = "/user/a1={aaa}/ttt/b1={bbbb}/xxx/yyy";
        // r7 = matchApi('/user/a1=aaa/ttt/b1=111q/xxx/yyy', rule);
        // t.deepEqual(r7, {aaa:'aaa', bbbb:'111q', __weight:4});
        Map<String, Object> r7 = PathMatcher.matchApi("/user/a1=aaa/ttt/b1=111q/xxx/yyy", rule);
        assertNotNull(r7);
        assertEquals("aaa", r7.get("aaa"));
        assertEquals("111q", r7.get("bbbb"));
        assertEquals(4, r7.get(PathMatcher.WEIGHT_KEY));
    }
}
