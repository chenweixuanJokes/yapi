package dev.yapi.bootstrap.e2e;

import com.fasterxml.jackson.databind.JsonNode;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.options.RequestOptions;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * e2e: Mock 服务主线。
 *
 * <p>对应 PLAN.md §5.5：建项目 → 建接口（JSON Schema 响应）→ 访问 /mock/{pid}/path 返回 mock 数据。
 */
class MockE2ETest extends BaseE2ETest {

    @Test
    void mock_returns_data_for_defined_interface() throws Exception {
        String jwt = registerAndLogin("e2e-mock-" + System.nanoTime(),
            "e2e-mock-" + System.nanoTime() + "@example.com", "pass1234");

        long groupId = createGroup(jwt);
        long pid = createProject(jwt, groupId);

        // 建分类
        APIResponse catResp = playwright.request().newContext()
            .post(baseUrl() + "/api/v1/projects/" + pid + "/categories",
                RequestOptions.create()
                    .setHeader("Content-Type", "application/json")
                    .setHeader("Authorization", "Bearer " + jwt)
                    .setData("{\"name\":\"默认\"}"));
        long catId = OM.readTree(catResp.text()).get("id").asLong();

        // 建接口（JSON Schema 响应）
        String schema = "{\"type\":\"object\",\"properties\":{\"id\":{\"type\":\"integer\"},"
            + "\"name\":{\"type\":\"string\"}},\"required\":[\"id\",\"name\"]}";
        APIResponse ifResp = playwright.request().newContext()
            .post(baseUrl() + "/api/v1/interfaces",
                RequestOptions.create()
                    .setHeader("Content-Type", "application/json")
                    .setHeader("Authorization", "Bearer " + jwt)
                    .setData(String.format(
                        "{\"title\":\"mock 接口\",\"path\":\"/user\",\"method\":\"GET\","
                            + "\"projectId\":%d,\"catid\":%d,\"resBodyType\":\"json\","
                            + "\"resBodyIsJsonSchema\":true,\"resBody\":\"%s\"}",
                        pid, catId, schema.replace("\"", "\\\""))));
        assertEquals(200, ifResp.status(), "建接口失败: " + ifResp.text());

        // 触发 mock（/mock/{pid}{basepath}{path}）
        APIResponse mockResp = playwright.request().newContext()
            .get(baseUrl() + "/mock/" + pid + "/e2e/user");
        assertEquals(200, mockResp.status(), "mock 应返回 200: " + mockResp.text());
        JsonNode mockBody = OM.readTree(mockResp.text());
        assertTrue(mockBody.has("id"), "mock 数据应含 id");
        assertTrue(mockBody.has("name"), "mock 数据应含 name");
    }

    private long createGroup(String jwt) throws Exception {
        APIResponse r = playwright.request().newContext()
            .post(baseUrl() + "/api/v1/groups",
                RequestOptions.create()
                    .setHeader("Content-Type", "application/json")
                    .setHeader("Authorization", "Bearer " + jwt)
                    .setData("{\"groupName\":\"e2e-mock-group\"}"));
        return OM.readTree(r.text()).get("id").asLong();
    }

    private long createProject(String jwt, long groupId) throws Exception {
        APIResponse r = playwright.request().newContext()
            .post(baseUrl() + "/api/v1/projects",
                RequestOptions.create()
                    .setHeader("Content-Type", "application/json")
                    .setHeader("Authorization", "Bearer " + jwt)
                    .setData(String.format(
                        "{\"name\":\"e2e-mock-proj\",\"basepath\":\"/e2e\",\"groupId\":%d}", groupId)));
        return OM.readTree(r.text()).get("id").asLong();
    }
}
