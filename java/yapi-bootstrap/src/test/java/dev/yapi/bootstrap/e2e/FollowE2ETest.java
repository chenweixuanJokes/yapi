package dev.yapi.bootstrap.e2e;

import com.fasterxml.jackson.databind.JsonNode;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.options.RequestOptions;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * e2e: 关注主线。
 *
 * <p>对应 PLAN.md §5.5 关注页：关注项目 → 关注列表出现 → 取消关注。
 */
class FollowE2ETest extends BaseE2ETest {

    @Test
    void follow_list_unfollow() throws Exception {
        String jwt = registerAndLogin("e2e-follow-" + System.nanoTime(),
            "e2e-follow-" + System.nanoTime() + "@example.com", "pass1234");

        long groupId = createGroup(jwt);
        long pid = createProject(jwt, groupId);

        // 关注
        APIResponse addResp = playwright.request().newContext()
            .post(baseUrl() + "/api/v1/users/me/follows/" + pid, authed(jwt));
        assertTrue(addResp.status() == 200 || addResp.status() == 201,
            "关注失败: " + addResp.text());

        // 关注列表
        APIResponse listResp = playwright.request().newContext()
            .get(baseUrl() + "/api/v1/users/me/follows", authed(jwt));
        assertEquals(200, listResp.status());
        assertTrue(listResp.text().contains(String.valueOf(pid)), "关注列表应含项目");

        // 取消关注
        APIResponse delResp = playwright.request().newContext()
            .delete(baseUrl() + "/api/v1/users/me/follows/" + pid, authed(jwt));
        assertEquals(204, delResp.status(), "取消关注失败: " + delResp.text());
    }

    private long createGroup(String jwt) throws Exception {
        APIResponse r = playwright.request().newContext()
            .post(baseUrl() + "/api/v1/groups",
                RequestOptions.create()
                    .setHeader("Content-Type", "application/json")
                    .setHeader("Authorization", "Bearer " + jwt)
                    .setData("{\"groupName\":\"e2e-follow-group\"}"));
        return OM.readTree(r.text()).get("id").asLong();
    }

    private long createProject(String jwt, long groupId) throws Exception {
        APIResponse r = playwright.request().newContext()
            .post(baseUrl() + "/api/v1/projects",
                RequestOptions.create()
                    .setHeader("Content-Type", "application/json")
                    .setHeader("Authorization", "Bearer " + jwt)
                    .setData(String.format(
                        "{\"name\":\"e2e-follow-proj\",\"basepath\":\"/e2e\",\"groupId\":%d}", groupId)));
        return OM.readTree(r.text()).get("id").asLong();
    }
}
