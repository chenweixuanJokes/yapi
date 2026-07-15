package dev.yapi.bootstrap.mock;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import dev.yapi.api.interface_.InterfaceApi.InterfaceRequest;
import dev.yapi.api.project.ProjectApi.ProjectRequest;
import dev.yapi.bootstrap.AbstractIntegrationTest;
import dev.yapi.domain.interface_.Interface;
import dev.yapi.domain.interface_.InterfaceRepository;
import dev.yapi.domain.project.Project;
import dev.yapi.domain.project.ProjectRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Mock 引擎集成测试：
 * <ul>
 *   <li>建项目 → 建分类 → 建接口（json-schema 响应）→ 调 /mock 触发 mock → 断言</li>
 *   <li>动态路由匹配（{@code :id} 形式）</li>
 * </ul>
 */
@SpringBootTest
class MockFlowTest extends AbstractIntegrationTest {

    @Autowired WebApplicationContext wac;
    @Autowired ProjectRepository projectRepo;
    @Autowired InterfaceRepository interfaceRepo;
    ObjectMapper om = new ObjectMapper();

    MockMvc mvc;

    @org.junit.jupiter.api.BeforeEach
    void setUp() { mvc = MockMvcBuilders.webAppContextSetup(wac).build(); }

    @Test
    void mock_json_schema_response() throws Exception {
        Project p = projectRepo.save(stubProject("mock-proj", "/mockbase"));
        String schema = "{\"type\":\"object\",\"properties\":{\"id\":{\"type\":\"integer\",\"minimum\":1,\"maximum\":10},\"name\":{\"type\":\"string\"}},\"required\":[\"id\",\"name\"]}";
        Interface intf = stubInterface(p.id(), "/user", "GET", schema);
        interfaceRepo.save(intf);

        MvcResult mr = mvc.perform(get("/mock/" + p.id() + "/mockbase/user"))
            .andReturn();
        System.out.println("[DEBUG mock_json_schema_response] status=" + mr.getResponse().getStatus()
            + " body=" + mr.getResponse().getContentAsString());

        mvc.perform(get("/mock/" + p.id() + "/mockbase/user"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").isNumber())
            .andExpect(jsonPath("$.name").isString());
    }

    @Test
    void mock_dynamic_route_match() throws Exception {
        Project p = projectRepo.save(stubProject("mock-dyn", ""));
        Interface intf = stubInterface(p.id(), "/user/:id", "GET",
            "{\"type\":\"object\",\"properties\":{\"id\":{\"type\":\"integer\"}},\"required\":[\"id\"]}");
        intf = new Interface(intf.id(), intf.title(), intf.uid(), intf.path(), intf.method(),
            intf.projectId(), intf.catid(), intf.editUid(), intf.status(), intf.desc(),
            intf.markdown(), "var", intf.queryPath(), intf.reqQuery(), intf.reqHeaders(),
            intf.reqParams(), intf.reqBodyType(), intf.reqBodyIsJsonSchema(),
            intf.reqBodyForm(), intf.reqBodyOther(), intf.resBodyType(), intf.resBody(),
            intf.resBodyIsJsonSchema(), intf.customFieldValue(), intf.apiOpened(),
            intf.index(), intf.tag(), intf.addTime(), intf.upTime());
        interfaceRepo.save(intf);

        mvc.perform(get("/mock/" + p.id() + "/user/123"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").isNumber());
    }

    private Project stubProject(String name, String basepath) {
        java.time.Instant now = java.time.Instant.now();
        return new Project(null, 1L, name, basepath, true, "test", 1L, "private",
            java.util.List.of(), null, null, null, null, null, null, false, false, true,
            null, now, now);
    }

    private Interface stubInterface(long projectId, String path, String method, String resBody) {
        java.time.Instant now = java.time.Instant.now();
        return new Interface(null, "test", 1L, path, method, projectId, 0L, 0L,
            "undone", "", null, "static", null, null, null, null,
            null, false, null, null, "json", resBody, true,
            null, false, 0, null, now, now);
    }
}
