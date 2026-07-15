package dev.yapi.infrastructure.commons;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 对应 {@code test/server/commons.test.js::verifyPath}。
 */
class ApiPathValidatorTest {

    @Test
    void verifyPath() {
        // t.false(verifyPath('a/b'))
        assertFalse(ApiPathValidator.verifyPath("a/b"));
        // t.true(verifyPath('/a:b/t/.api/k_-/tt'))
        assertTrue(ApiPathValidator.verifyPath("/a:b/t/.api/k_-/tt"));
        // t.true(verifyPath('/a:b/t/.api/k_-/tt/'))
        assertTrue(ApiPathValidator.verifyPath("/a:b/t/.api/k_-/tt/"));
    }
}
