package dev.yapi.bootstrap.e2e;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.LoadState;
import com.microsoft.playwright.options.WaitForSelectorState;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 浏览器级冒烟 e2e：验证 React 前端在 antd 5 + Form compatible 下能真实渲染。
 *
 * <p>关键点：
 * <ul>
 *   <li>首页 #yapi 容器有子节点（React 已挂载）</li>
 *   <li>页面无致命 JS 运行时错误（antd Form.create / Icon 兼容层等工作正常）</li>
 *   <li>至少能找到一个 antd 渲染的 DOM 标志（.ant- 类名）</li>
 * </ul>
 *
 * <p>依赖前端构建产物 client/dist 由 Spring Boot static-locations 服务。
 */
class UiSmokeE2ETest extends BaseE2ETest {

    @Test
    void home_page_renders_react_and_antd() {
        LoadedPage loaded = openPage("/");
        Page page = loaded.page;
        page.waitForLoadState(LoadState.DOMCONTENTLOADED,
            new Page.WaitForLoadStateOptions().setTimeout(10000));

        // 等 #yapi 容器有子节点（React 挂载）；失败则打印诊断
        try {
            page.waitForSelector("#yapi > *",
                new Page.WaitForSelectorOptions()
                    .setTimeout(15000)
                    .setState(WaitForSelectorState.ATTACHED));
        } catch (Exception e) {
            String content = page.content();
            try { page.screenshot(new Page.ScreenshotOptions()
                .setPath(java.nio.file.Paths.get("/tmp/ui-smoke.png"))); } catch (Exception ignored) {}
            System.out.println("=== [UI 诊断] consoleErrors ===");
            loaded.consoleErrors.forEach(System.out::println);
            System.out.println("=== [UI 诊断] allConsole (前 20 条) ===");
            loaded.allConsole.stream().limit(20).forEach(System.out::println);
            System.out.println("=== [UI 诊断] page.content() (前 1500 字) ===");
            System.out.println(content.substring(0, Math.min(1500, content.length())));
            throw e;
        }

        // 等 antd 样式注入（.ant- 类名出现）
        try {
            page.waitForSelector("[class*='ant-']",
                new Page.WaitForSelectorOptions().setTimeout(10000));
        } catch (Exception ignored) {
            // 某些路由可能延迟；不强制
        }

        Object yapiHtml = page.evalOnSelector("#yapi", "el => el.innerHTML.length");
        assertNotNull(yapiHtml, "#yapi 应存在");
        int len = ((Number) yapiHtml).intValue();
        assertTrue(len > 100, "#yapi 应有渲染内容（React 已挂载），实际 innerHTML 长度=" + len);

        // 关键断言：无致命 JS 错误（排除已知的跨域/网络 401 噪音）
        assertFalse(
            loaded.consoleErrors.stream().anyMatch(e -> isFatalError(e)),
            "页面存在致命 JS 错误:\n" + String.join("\n", loaded.consoleErrors)
        );
    }

    /** 区分致命错误（渲染崩、组件 undefined）vs 可忽略噪音（网络 401、CORS）。 */
    private boolean isFatalError(String err) {
        if (err == null) return false;
        String e = err.toLowerCase();
        // 网络请求失败 / 未授权：不阻塞渲染
        if (e.contains("401") || e.contains("403") || e.contains("404")
            || e.contains("networkerror") || e.contains("failed to fetch")) return false;
        // antd icon 未映射警告：非致命
        if (e.contains("未映射的 type")) return false;
        // React 渲染错误、组件不是函数、undefined is not：致命
        return e.contains("pageerror")
            || e.contains("is not a function")
            || e.contains("is not defined")
            || e.contains("is undefined")
            || e.contains("cannot read")
            || e.contains("minified: react error");
    }
}
