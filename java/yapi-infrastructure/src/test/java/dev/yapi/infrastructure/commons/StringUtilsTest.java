package dev.yapi.infrastructure.commons;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * 对应 {@code test/server/commons.test.js::trim/ltrim/rtrim}。
 */
class StringUtilsTest {

    @Test
    void trim() {
        // t.is(trim(" a   b  ksjdfk    "), 'a   b  ksjdfk')
        assertEquals("a   b  ksjdfk", StringUtils.trim(" a   b  ksjdfk    "));
        // t.is(trim(1), '1')
        assertEquals("1", StringUtils.trim(1));
    }

    @Test
    void ltrim() {
        // t.is(ltrim(" a   b  ksjdfk    "), 'a   b  ksjdfk    ')
        assertEquals("a   b  ksjdfk    ", StringUtils.ltrim(" a   b  ksjdfk    "));
        assertEquals("1", StringUtils.ltrim(1));
    }

    @Test
    void rtrim() {
        // t.is(rtrim(" a   b  ksjdfk    "), ' a   b  ksjdfk')
        assertEquals(" a   b  ksjdfk", StringUtils.rtrim(" a   b  ksjdfk    "));
        assertEquals("1", StringUtils.rtrim(1));
    }

    @Test
    void nullSafe() {
        assertNull(StringUtils.trim(null));
        assertNull(StringUtils.ltrim(null));
        assertNull(StringUtils.rtrim(null));
        assertEquals("", StringUtils.trim(""));
    }
}
