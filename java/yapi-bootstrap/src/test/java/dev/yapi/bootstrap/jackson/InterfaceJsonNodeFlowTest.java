package dev.yapi.bootstrap.jackson;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import dev.yapi.api.user.AuthApi.RegisterRequest;
import dev.yapi.bootstrap.AbstractIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 验证 record DTO 中 JsonNode 字段在不同输入形态下的反序列化：
 * <ul>
 *   <li>合法 JSON object / array → 正常解析</li>
 *   <li>缺字段（不发送）→ 不报错（record 字段为 null）</li>
 *   <li>字段值为 null → 不报错</li>
 *   <li>空数组 [] → 正常解析</li>
 * </ul>
 *
 * <p>关键点：关注 HTTP 反序列化是否抛 400，不关心业务结果（projectId 不存在会返回 4xx/5xx 业务异常，
 * 但只要不是 400 MismatchedInputException 即可）。
 */
@SpringBootTest
class InterfaceJsonNodeFlowTest extends AbstractIntegrationTest {

    @Autowired WebApplicationContext wac;
    ObjectMapper om = new ObjectMapper();
    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(wac)
            .apply(SecurityMockMvcConfigurers.springSecurity())
            .build();
    }

    @Test
    void interface_with_full_json_node_fields_accepted() throws Exception {
        String token = registerAndLogin("jsonnode1@example.com");
        String body = """
            {
              "title": "测试接口",
              "path": "/test",
              "method": "GET",
              "projectId": 1,
              "catid": 1,
              "reqQuery": [{"name":"q","required":"1","desc":"关键词"}],
              "reqHeaders": [{"name":"X-Token","required":"1"}],
              "reqParams": [],
              "reqBodyForm": [],
              "queryPath": {"path":"/test","params":[]},
              "tag": ["v1","stable"]
            }""";
        // projectId=1 不存在 → 业务层会抛 4xx/5xx，但不应是 400 反序列化错误
        int status = mvc.perform(post("/api/v1/interfaces")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andReturn().getResponse().getStatus();
        assertNot400Deserialization(status);
    }

    @Test
    void interface_with_missing_json_node_fields_accepted() throws Exception {
        String token = registerAndLogin("jsonnode2@example.com");
        // 完全不发送任何 JsonNode 字段
        String body = """
            {"title":"t","path":"/x","method":"GET","projectId":1,"catid":1}""";
        int status = mvc.perform(post("/api/v1/interfaces")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andReturn().getResponse().getStatus();
        assertNot400Deserialization(status);
    }

    @Test
    void interface_with_null_json_node_fields_accepted() throws Exception {
        String token = registerAndLogin("jsonnode3@example.com");
        String body = """
            {"title":"t","path":"/x","method":"GET","projectId":1,"catid":1,
             "reqQuery":null,"reqHeaders":null,"reqParams":null,
             "reqBodyForm":null,"queryPath":null,"tag":null}""";
        int status = mvc.perform(post("/api/v1/interfaces")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andReturn().getResponse().getStatus();
        assertNot400Deserialization(status);
    }

    @Test
    void interface_with_empty_array_fields_accepted() throws Exception {
        String token = registerAndLogin("jsonnode4@example.com");
        String body = """
            {"title":"t","path":"/x","method":"GET","projectId":1,"catid":1,
             "reqQuery":[],"reqHeaders":[],"reqParams":[],"reqBodyForm":[],"queryPath":{"path":"/x","params":[]},"tag":[]}""";
        int status = mvc.perform(post("/api/v1/interfaces")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andReturn().getResponse().getStatus();
        assertNot400Deserialization(status);
    }

    private String registerAndLogin(String email) throws Exception {
        RegisterRequest reg = new RegisterRequest("u_" + System.nanoTime(), email, "password1");
        MvcResult r = mvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(om.writeValueAsString(reg)))
            .andExpect(status().isOk()).andReturn();
        JsonNode body = om.readTree(r.getResponse().getContentAsString());
        return body.get("token").asText();
    }

    private void assertNot400Deserialization(int status) {
        // 400 业务校验（@NotBlank 等）是允许的；只拒绝反序列化层面的 400
        // 反序列化 400 由 Spring 默认 HttpMessageNotReadableException 触发，body 含 "JSON parse error"
        // 业务异常返回 4xx/5xx 但走 ProblemDetails，code 不是 deser 失败
        if (status == 400) {
            throw new AssertionError("反序列化失败：HTTP 400。JsonNode 字段未能兜底处理。");
        }
    }
}
