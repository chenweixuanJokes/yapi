package dev.yapi.application.mock;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import dev.yapi.domain.common.NotFoundException;
import dev.yapi.domain.common.ValidationException;
import dev.yapi.domain.interface_.Interface;
import dev.yapi.domain.interface_.InterfaceRepository;
import dev.yapi.domain.project.Project;
import dev.yapi.domain.project.ProjectRepository;
import dev.yapi.domain.mock.engine.JsonSchemaFaker;
import dev.yapi.domain.mock.engine.MockExtraRenderer;
import dev.yapi.domain.mock.engine.MockJsTemplateRenderer;
import dev.yapi.domain.mock.engine.PathMatcher;
import dev.yapi.domain.mock.engine.StrictModeValidator;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Mock 服务：根据 /mock/{projectId}/** 找接口并生成 mock 响应。
 *
 * <p>对应原 {@code server/middleware/mockServer.js} 的核心流程：
 * <ol>
 *   <li>去掉 basepath</li>
 *   <li>先按精确 path + method 查</li>
 *   <li>找不到再按 type='var' 动态路由匹配（{@link PathMatcher}）</li>
 *   <li>strice 模式校验必填参数（{@link StrictModeValidator}）</li>
 *   <li>res_body_type='json' 时：
 *     <ul>
 *       <li>res_body_is_json_schema=true：用 {@link JsonSchemaFaker} 生成</li>
 *       <li>false：用 {@link MockExtraRenderer} 渲染 ${body.x}/${query.x} 占位</li>
 *     </ul>
 *   </li>
 *   <li>对结果跑 {@link MockJsTemplateRenderer}（支持 {@code @string} 等指令）</li>
 * </ol>
 */
@Service
public class MockService {

    private static final ObjectMapper M = new ObjectMapper();

    private final ProjectRepository projectRepo;
    private final InterfaceRepository interfaceRepo;
    private final MockScriptSandbox sandbox;

    public MockService(ProjectRepository projectRepo, InterfaceRepository interfaceRepo, MockScriptSandbox sandbox) {
        this.projectRepo = projectRepo;
        this.interfaceRepo = interfaceRepo;
        this.sandbox = sandbox;
    }

    /**
     * 执行 mock 请求。
     *
     * @param projectId  目标项目 id
     * @param fullPath   去掉 basepath 后的接口路径（如 /api/user/tom）
     * @param method     HTTP 方法
     * @param query      请求 query（JsonNode object）
     * @param body       请求 body（JsonNode）
     * @return mock 响应（JsonNode）
     */
    public JsonNode mock(long projectId, String fullPath, String method, JsonNode query, JsonNode body) {
        Project project = projectRepo.findById(projectId)
            .orElseThrow(() -> new NotFoundException("项目不存在: " + projectId));

        String relativePath = stripBasepath(fullPath, project.basepath());
        Interface match = findInterface(projectId, relativePath, method.toUpperCase());
        if (match == null) {
            throw new NotFoundException("未找到匹配的 mock 接口: " + relativePath + " (" + method + ")");
        }

        if (Boolean.TRUE.equals(project.strice())) {
            StrictModeValidator.Result r = StrictModeValidator.validate(
                toJsonNode(match), query, body);
            if (!r.valid()) {
                throw new ValidationException("接口字段验证不通过: " + r.message());
            }
        }

        JsonNode template = renderResponse(match, query, body);

        // 项目级 mock 脚本：若 project.projectMockScript 非空，让脚本有机会改写 mockJson/httpCode/delay
        String projectScript = project.projectMockScript();
        if (projectScript != null && !projectScript.isBlank() && sandbox.isAvailable()) {
            Map<String, Object> ctx = new HashMap<>();
            ctx.put("mockJson", M.convertValue(template, Map.class));
            ctx.put("httpCode", 200);
            ctx.put("delay", 0);
            Map<String, Object> result = sandbox.execute(projectScript, ctx);
            Object mockJson = result.get("mockJson");
            if (mockJson != null) {
                template = M.valueToTree(mockJson);
            }
        }
        return template;
    }

    private String stripBasepath(String fullPath, String basepath) {
        if (basepath == null || basepath.isBlank()) return fullPath;
        if (fullPath.startsWith(basepath)) return fullPath.substring(basepath.length());
        return fullPath;
    }

    private Interface findInterface(long projectId, String path, String method) {
        // 1) 精确匹配
        List<Interface> exact = interfaceRepo.findByProjectIdAndPathAndMethod(projectId, path, method);
        if (!exact.isEmpty()) return exact.get(0);

        // 2) 动态路由匹配
        List<Interface> varInterfaces = interfaceRepo.findVarByProjectIdAndMethod(projectId, method);
        Interface best = null;
        int bestWeight = -1;
        for (Interface i : varInterfaces) {
            Map<String, Object> params = PathMatcher.matchApi(path, i.path());
            if (params != null) {
                int weight = params.containsKey(PathMatcher.WEIGHT_KEY) ? ((Number) params.get(PathMatcher.WEIGHT_KEY)).intValue() : 0;
                if (weight >= bestWeight) {
                    bestWeight = weight;
                    best = i;
                }
            }
        }
        return best;
    }

    private JsonNode renderResponse(Interface i, JsonNode query, JsonNode body) {
        if (!"json".equals(i.resBodyType())) {
            return JsonNodeFactory.instance.textNode(i.resBody() == null ? "" : i.resBody());
        }

        JsonNode template;
        if (Boolean.TRUE.equals(i.resBodyIsJsonSchema())) {
            // json-schema
            try {
                JsonNode schema = M.readTree(i.resBody() == null ? "{}" : i.resBody());
                template = JsonSchemaFaker.fake(schema);
            } catch (Exception e) {
                template = JsonNodeFactory.instance.textNode("invalid schema: " + e.getMessage());
            }
        } else {
            // mock-extra：${body.x}/${query.x} 占位
            ObjectNode ctx = JsonNodeFactory.instance.objectNode();
            if (query != null) ctx.set("query", query);
            if (body != null) ctx.set("body", body);
            try {
                JsonNode raw = M.readTree(i.resBody() == null ? "{}" : i.resBody());
                template = MockExtraRenderer.render(raw, ctx);
            } catch (Exception e) {
                template = JsonNodeFactory.instance.textNode(i.resBody() == null ? "" : i.resBody());
            }
        }

        // mockjs 模板渲染
        return MockJsTemplateRenderer.render(template);
    }

    private JsonNode toJsonNode(Interface i) {
        ObjectNode node = JsonNodeFactory.instance.objectNode();
        node.put("req_body_type", i.reqBodyType());
        node.put("req_body_is_json_schema", Boolean.TRUE.equals(i.reqBodyIsJsonSchema()));
        if (i.reqQuery() != null) node.set("req_query", i.reqQuery());
        if (i.reqBodyForm() != null) node.set("req_body_form", i.reqBodyForm());
        if (i.reqBodyOther() != null) {
            try { node.set("req_body_other", M.readTree(i.reqBodyOther())); }
            catch (Exception ignored) {}
        }
        return node;
    }
}
