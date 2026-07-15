package dev.yapi.bootstrap.e2e;

import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.options.RequestOptions;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * e2e: 登录/注册核心流程。
 *
 * <p>对应 PLAN.md §5.5 登录注册页主线：注册新账号 → 登录成功；错误密码登录失败。
 */
class LoginE2ETest extends BaseE2ETest {

    @Test
    void register_then_login_success() {
        String email = "e2e-login-" + System.nanoTime() + "@example.com";
        APIResponse reg = playwright.request().newContext()
            .post(baseUrl() + "/api/v1/auth/register",
                RequestOptions.create()
                    .setHeader("Content-Type", "application/json")
                    .setData(String.format(
                        "{\"username\":\"e2e-user\",\"email\":\"%s\",\"password\":\"pass1234\"}", email)));
        assertEquals(200, reg.status(), "注册应成功: " + reg.text());
        assertTrue(reg.text().contains("token"), "注册响应应含 token");

        String jwt = login(email, "pass1234");
        assertTrue(jwt.length() > 10, "JWT 应非空");
    }

    @Test
    void wrong_password_login_fails_401() {
        String email = "e2e-wrong-" + System.nanoTime() + "@example.com";
        registerAndLogin("e2e-wrong", email, "correct-pass");

        APIResponse resp = playwright.request().newContext()
            .post(baseUrl() + "/api/v1/auth/login",
                RequestOptions.create()
                    .setHeader("Content-Type", "application/json")
                    .setData(String.format(
                        "{\"email\":\"%s\",\"password\":\"wrong-pass\"}", email)));
        assertEquals(401, resp.status(), "错误密码应返回 401");
        assertTrue(resp.text().contains("AUTH_FAILED"), "应含 AUTH_FAILED 错误码");
    }
}
