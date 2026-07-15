package dev.yapi.infrastructure.commons;

import dev.yapi.infrastructure.commons.PathVariableResolver.Param;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 对应 {@code test/server/commons.test.js::handleVarPath/handleVarPath2/handleVarPath4}。
 */
class PathVariableResolverTest {

    @Test
    void handleVarPath_colonSegment() {
        // /a/:id → [{name:'id', desc:''}]
        List<Param> result = new ArrayList<>();
        PathVariableResolver.handleVarPath("/a/:id", result);
        assertEquals(1, result.size());
        assertEquals("id", result.get(0).name());
        assertEquals("", result.get(0).desc());
    }

    @Test
    void handleVarPath_braceSegment() {
        // /a/{id} → [{name:'id', desc:''}]
        List<Param> result = new ArrayList<>();
        PathVariableResolver.handleVarPath("/a/{id}", result);
        assertEquals(1, result.size());
        assertEquals("id", result.get(0).name());
        assertEquals("", result.get(0).desc());
    }

    @Test
    void handleVarPath_mixedSegments() {
        // /a/id={id}/tt/:sub/kk → 顺序：sub, id（原 JS 用 underscore _.find 去重，先出现先记）
        List<Param> result = new ArrayList<>();
        PathVariableResolver.handleVarPath("/a/id={id}/tt/:sub/kk", result);
        assertEquals(2, result.size());
        // 先匹配 :sub（split-by-/: 先于 regex），再匹配 {id}
        assertEquals("sub", result.get(0).name());
        assertEquals("id", result.get(1).name());
    }

    @Test
    void handleVarPath_empty() {
        List<Param> result = new ArrayList<>();
        PathVariableResolver.handleVarPath(null, result);
        assertEquals(0, result.size());
    }
}
