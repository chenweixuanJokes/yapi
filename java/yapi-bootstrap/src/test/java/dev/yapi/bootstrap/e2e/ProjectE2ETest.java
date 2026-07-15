package dev.yapi.bootstrap.e2e;

import com.fasterxml.jackson.databind.JsonNode;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.options.RequestOptions;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * e2e: 分组 → 项目 主线。
 *
 * <p>对应 PLAN.md §5.5：建分组 → 列表出现 → 建项目（关联分组）→ 查询项目。
 */
class ProjectE2ETest extends BaseE2ETest {

    @Test
    void create_group_then_project() throws Exception {
        String jwt = registerAndLogin("e2e-proj-" + System.nanoTime(),
            "e2e-proj-" + System.nanoTime() + "@example.com", "pass1234");

        // 1) 建分组
        APIResponse groupResp = playwright.request().newContext()
            .post(baseUrl() + "/api/v1/groups",
                RequestOptions.create()
                    .setHeader("Content-Type", "application/json")
                    .setHeader("Authorization", "Bearer " + jwt)
                    .setData("{\"groupName\":\"e2e-group\",\"description\":\"测试分组\"}"));
        assertTrue(groupResp.status() == 200 || groupResp.status() == 201,
            "建分组应成功: " + groupResp.text());
        JsonNode group = OM.readTree(groupResp.text());
        Long groupId = group.get("id").asLong();
        assertNotNull(groupId);

        // 2) 列分组
        APIResponse listResp = playwright.request().newContext()
            .get(baseUrl() + "/api/v1/groups", authed(jwt));
        assertEquals(200, listResp.status());
        assertTrue(listResp.text().contains(String.valueOf(groupId)), "分组列表应含新建分组");

        // 3) 建项目（关联分组）
        APIResponse projResp = playwright.request().newContext()
            .post(baseUrl() + "/api/v1/projects",
                RequestOptions.create()
                    .setHeader("Content-Type", "application/json")
                    .setHeader("Authorization", "Bearer " + jwt)
                    .setData(String.format(
                        "{\"name\":\"e2e-project\",\"basepath\":\"/e2e\",\"description\":\"测试项目\",\"groupId\":%d}",
                        groupId)));
        assertTrue(projResp.status() == 200 || projResp.status() == 201,
            "建项目应成功: " + projResp.text());

        // 4) 查项目
        JsonNode proj = OM.readTree(projResp.text());
        Long pid = proj.get("id").asLong();
        APIResponse getResp = playwright.request().newContext()
            .get(baseUrl() + "/api/v1/projects/" + pid, authed(jwt));
        assertEquals(200, getResp.status(), "查项目应成功");
    }
}
