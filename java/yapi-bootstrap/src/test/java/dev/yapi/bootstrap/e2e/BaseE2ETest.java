package dev.yapi.bootstrap.e2e;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import dev.yapi.bootstrap.AbstractIntegrationTest;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Playwright e2e 测试基类。
 *
 * <p>用真实 PG 容器 + Spring Boot RANDOM_PORT + Playwright headless Chromium。
 * 前端静态资源需先构建（npm run build-client → client/dist），由 Spring Boot static-locations 服务。
 *
 * <p>子类用 {@link #baseUrl()} 拼接路径，用 {@link #login(String, String)} 拿 JWT 注入浏览器 localStorage。
 */
@Tag("e2e")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public abstract class BaseE2ETest extends AbstractIntegrationTest {

    @LocalServerPort
    protected int port;

    protected static Playwright playwright;
    protected static Browser browser;
    protected static final ObjectMapper OM = new ObjectMapper();

    @BeforeAll
    static void startPlaywright() {
        playwright = Playwright.create();
    }

    @AfterAll
    static void stopPlaywright() {
        if (browser != null) {
            browser.close();
            browser = null;
        }
        if (playwright != null) {
            playwright.close();
            playwright = null;
        }
    }

    protected String baseUrl() {
        return "http://localhost:" + port;
    }

    /**
     * 启动 headless Chromium（懒加载，仅浏览器 e2e 用）。
     * 收集控制台错误便于断言页面无 JS 运行时异常。
     */
    protected BrowserContext newBrowserContext() {
        if (browser == null) {
            browser = playwright.chromium().launch(new BrowserType.LaunchOptions()
                .setHeadless(true)
                .setArgs(java.util.List.of("--no-sandbox")));
        }
        return browser.newContext();
    }

    /** 打开页面并收集 console 错误。 */
    protected static class LoadedPage {
        public final Page page;
        public final List<String> consoleErrors;
        public final List<String> allConsole;
        LoadedPage(Page p, List<String> errs, List<String> all) { this.page = p; this.consoleErrors = errs; this.allConsole = all; }
    }

    protected LoadedPage openPage(String path) {
        BrowserContext ctx = newBrowserContext();
        Page page = ctx.newPage();
        List<String> errors = Collections.synchronizedList(new ArrayList<>());
        List<String> all = Collections.synchronizedList(new ArrayList<>());
        page.onConsoleMessage(msg -> {
            all.add("[" + msg.type() + "] " + msg.text());
            if ("error".equals(msg.type())) {
                errors.add(msg.text());
            }
        });
        page.onPageError(err -> errors.add("PAGEERROR: " + err));
        // 注入 window.onerror 捕获，打印 filename:lineno:colno 便于定位崩溃点
        page.addInitScript(
            "window.addEventListener('error', function(e) {"
            + "  console.log('WINDOW_ERROR ' + (e.filename||'?') + ':' + (e.lineno||0) + ':' + (e.colno||0) + ' ' + (e.message||''))"
            + "});");
        page.navigate(baseUrl() + path);
        return new LoadedPage(page, errors, all);
    }

    /**
     * 用账号密码登录，返回 JWT。
     * <p>失败抛 AssertionError（含响应体），便于定位。
     */
    protected String login(String email, String password) {
        String body = String.format("{\"email\":\"%s\",\"password\":\"%s\"}", email, password);
        APIResponse resp = playwright.request().newContext()
            .post(baseUrl() + "/api/v1/auth/login",
                com.microsoft.playwright.options.RequestOptions.create()
                    .setHeader("Content-Type", "application/json")
                    .setData(body));
        if (resp.status() != 200) {
            throw new AssertionError("登录失败 status=" + resp.status() + " body=" + resp.text());
        }
        try {
            JsonNode root = OM.readTree(resp.text());
            return root.get("token").asText();
        } catch (Exception e) {
            throw new AssertionError("解析登录响应失败: " + e.getMessage());
        }
    }

    /**
     * 注册新账号并登录，返回 JWT。用于 e2e 测试创建临时账号。
     */
    protected String registerAndLogin(String username, String email, String password) {
        String body = String.format(
            "{\"username\":\"%s\",\"email\":\"%s\",\"password\":\"%s\"}", username, email, password);
        APIResponse resp = playwright.request().newContext()
            .post(baseUrl() + "/api/v1/auth/register",
                com.microsoft.playwright.options.RequestOptions.create()
                    .setHeader("Content-Type", "application/json")
                    .setData(body));
        if (resp.status() != 200) {
            // 可能已注册，直接登录
            return login(email, password);
        }
        try {
            JsonNode root = OM.readTree(resp.text());
            return root.get("token").asText();
        } catch (Exception e) {
            throw new AssertionError("解析注册响应失败: " + e.getMessage());
        }
    }

    /** 带 JWT 的请求头构造。 */
    protected com.microsoft.playwright.options.RequestOptions authed(String jwt) {
        return com.microsoft.playwright.options.RequestOptions.create()
            .setHeader("Authorization", "Bearer " + jwt);
    }
}
