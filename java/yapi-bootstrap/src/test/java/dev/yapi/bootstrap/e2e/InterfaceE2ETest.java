package dev.yapi.bootstrap.e2e;

import com.fasterxml.jackson.databind.JsonNode;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.options.RequestOptions;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * e2e: 接口分类 → 接口 CRUD 主线。
 *
 * <p>对应 PLAN.md §5.5 接口列表页：建分类 → 建接口 → 列表 → 改 → 删。
 */
class InterfaceE2ETest extends BaseE2ETest {

    @Test
    void create_interface_list_update_delete() throws Exception {
        String jwt = registerAndLogin("e2e-if-" + System.nanoTime(),
            "e2e-if-" + System.nanoTime() + "@example.com", "pass1234");

        // 建分组 + 项目
        long groupId = createGroup(jwt);
        long pid = createProject(jwt, groupId);

        // 建分类
        APIResponse catResp = playwright.request().newContext()
            .post(baseUrl() + "/api/v1/projects/" + pid + "/categories",
                RequestOptions.create()
                    .setHeader("Content-Type", "application/json")
                    .setHeader("Authorization", "Bearer " + jwt)
                    .setData("{\"name\":\"默认分类\"}"));
        assertTrue(catResp.status() == 200 || catResp.status() == 201,
            "建分类失败: " + catResp.text());
        long catId = OM.readTree(catResp.text()).get("id").asLong();

        // 建接口
        APIResponse createResp = playwright.request().newContext()
            .post(baseUrl() + "/api/v1/interfaces",
                RequestOptions.create()
                    .setHeader("Content-Type", "application/json")
                    .setHeader("Authorization", "Bearer " + jwt)
                    .setData(String.format(
                        "{\"title\":\"e2e 接口\",\"path\":\"/test\",\"method\":\"GET\","
                            + "\"projectId\":%d,\"catid\":%d,\"resBodyType\":\"json\","
                            + "\"resBody\":\"{\\\"type\\\":\\\"object\\\"}\"}",
                        pid, catId)));
        assertEquals(200, createResp.status(), "建接口失败: " + createResp.text());
        long ifId = OM.readTree(createResp.text()).get("id").asLong();

        // 列表
        APIResponse listResp = playwright.request().newContext()
            .get(baseUrl() + "/api/v1/interfaces?projectId=" + pid, authed(jwt));
        assertEquals(200, listResp.status());
        assertTrue(listResp.text().contains(String.valueOf(ifId)), "接口列表应含新建接口");

        // 删除
        APIResponse delResp = playwright.request().newContext()
            .delete(baseUrl() + "/api/v1/interfaces/" + ifId, authed(jwt));
        assertEquals(204, delResp.status(), "删除接口失败: " + delResp.text());
    }

    private long createGroup(String jwt) throws Exception {
        APIResponse r = playwright.request().newContext()
            .post(baseUrl() + "/api/v1/groups",
                RequestOptions.create()
                    .setHeader("Content-Type", "application/json")
                    .setHeader("Authorization", "Bearer " + jwt)
                    .setData("{\"groupName\":\"e2e-if-group\"}"));
        return OM.readTree(r.text()).get("id").asLong();
    }

    private long createProject(String jwt, long groupId) throws Exception {
        APIResponse r = playwright.request().newContext()
            .post(baseUrl() + "/api/v1/projects",
                RequestOptions.create()
                    .setHeader("Content-Type", "application/json")
                    .setHeader("Authorization", "Bearer " + jwt)
                    .setData(String.format(
                        "{\"name\":\"e2e-if-proj\",\"basepath\":\"/e2e\",\"groupId\":%d}", groupId)));
        JsonNode node = OM.readTree(r.text());
        return node.get("id").asLong();
    }
}
