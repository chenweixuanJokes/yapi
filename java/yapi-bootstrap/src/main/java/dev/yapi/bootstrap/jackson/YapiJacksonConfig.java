package dev.yapi.bootstrap.jackson;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.jackson.JacksonComponent;
import org.springframework.context.annotation.Configuration;
import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonGenerator;
import tools.jackson.core.JsonParser;
import tools.jackson.core.TreeNode;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.ValueSerializer;

import java.io.IOException;

/**
 * Jackson 2 JsonNode 与 Jackson 3 HTTP 层桥接。
 *
 * <p>Spring Boot 4 默认 HTTP 层用 Jackson 3（{@code tools.jackson.core.*}），但项目 record DTO 中
 * 大量字段类型为 {@code com.fasterxml.jackson.databind.JsonNode}（Jackson 2 抽象类），Jackson 3
 * 无法原生反序列化。本配置注册一对 ValueSerializer / ValueDeserializer，用 Jackson 2 的
 * ObjectMapper 做 raw JSON 桥接。
 *
 * <p>对合法输入（object/array/scalar/null），等价于"先 toString 再 readTree"；对 Jackson 3
 * 无法直接映射的边界场景（如缺字段、null 值），降级为 NullNode / MissingNode，避免抛
 * MismatchedInputException。
 */
@Configuration
public class YapiJacksonConfig {

    /** 复用同一个 Jackson 2 ObjectMapper，避免每次请求新建。 */
    static final ObjectMapper LEGACY_MAPPER = new ObjectMapper();

    /**
     * 反序列化器：Jackson 3 tree → String → Jackson 2 JsonNode。
     *
     * <p>{@link JacksonComponent} 注解会被 {@code JacksonComponentModule} 自动扫描并注册到
     * Spring Boot 4 默认的 Jackson 3 ObjectMapper。
     */
    @JacksonComponent(type = com.fasterxml.jackson.databind.JsonNode.class)
    public static class LegacyJsonNodeDeserializer extends ValueDeserializer<JsonNode> {

        @Override
        public JsonNode deserialize(JsonParser p, DeserializationContext ctxt) throws JacksonException {
            TreeNode tree = p.readValueAsTree();
            if (tree == null) {
                return null;
            }
            try {
                return LEGACY_MAPPER.readTree(tree.toString());
            } catch (IOException e) {
                return null;
            }
        }

        @Override
        public Object getNullValue(DeserializationContext ctxt) {
            // 返回 Java null（而非 NullNode）：让 record 字段为 null，
            // 这样 JdbcRepository 的 `field == null ? "[]"` 兜底生效，避免写空串到 jsonb 列
            return null;
        }

        @Override
        public Object getAbsentValue(DeserializationContext ctxt) {
            return null;
        }
    }

    /** 序列化器：Jackson 2 JsonNode → String → Jackson 3 raw write。 */
    @JacksonComponent(type = com.fasterxml.jackson.databind.JsonNode.class)
    public static class LegacyJsonNodeSerializer extends ValueSerializer<JsonNode> {

        @Override
        public void serialize(JsonNode value, JsonGenerator g, SerializationContext ctxt) throws JacksonException {
            if (value == null || value.isNull()) {
                g.writeNull();
                return;
            }
            // writeRawValue 告诉 generator "这串文本就是合法 JSON，直接当 value 写入"
            // 这样绕过 Jackson 3 的 tree 期望，让 Jackson 2 JsonNode.toString() 直接落盘
            g.writeRawValue(value.toString());
        }
    }
}
