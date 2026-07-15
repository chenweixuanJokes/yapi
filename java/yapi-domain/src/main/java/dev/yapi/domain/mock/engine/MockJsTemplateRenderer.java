package dev.yapi.domain.mock.engine;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.node.TextNode;

import java.security.SecureRandom;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Mockjs 模板渲染（简化版 Java 端口）。
 *
 * <p>支持常用指令：
 * <ul>
 *   <li>{@code @string} {@code @integer} {@code @boolean} {@code @natural}</li>
 *   <li>{@code @datetime} {@code @date} {@code @time} {@code @now} {@code @timestamp}</li>
 *   <li>{@code @cname} {@code @name} {@code @ctitle} {@code @cparagraph}</li>
 *   <li>{@code @pick(arr)} —— 从数组中随机取</li>
 *   <li>{@code @url} {@code @ip} {@code @email}</li>
 * </ul>
 *
 * <p>不支持 mockjs 的 Random 函数库全集（按需扩展）。
 */
public final class MockJsTemplateRenderer {

    private static final Pattern DIRECTIVE = Pattern.compile("@(\\w+)(?:\\(([^)]*)\\))?");
    private static final java.util.Map<String, String> CN_FAMILY = java.util.Map.ofEntries(
        java.util.Map.entry("赵", ""), java.util.Map.entry("钱", ""), java.util.Map.entry("孙", ""), java.util.Map.entry("李", ""),
        java.util.Map.entry("周", ""), java.util.Map.entry("吴", ""), java.util.Map.entry("郑", ""), java.util.Map.entry("王", ""),
        java.util.Map.entry("冯", ""), java.util.Map.entry("陈", ""), java.util.Map.entry("楚", ""), java.util.Map.entry("魏", ""),
        java.util.Map.entry("蒋", ""), java.util.Map.entry("沈", ""), java.util.Map.entry("韩", ""), java.util.Map.entry("杨", ""),
        java.util.Map.entry("朱", ""), java.util.Map.entry("秦", ""), java.util.Map.entry("尤", ""), java.util.Map.entry("许", "")
    );

    private static final String[] CN_GIVEN_NAMES = {"伟", "芳", "娜", "秀英", "敏", "静", "丽", "强", "磊", "洋", "勇", "军", "杰", "娟", "涛", "明", "超", "霞", "平", "刚"};
    private static final String[] CN_TITLES = {"公司", "集团", "科技", "网络", "信息", "服务", "中心"};
    private static final String[] PARAGRAPHS = {"今夜月色很美。", "项目顺利上线。", "团队协作默契。", "代码质量稳步提升。", "测试覆盖率达标。"};

    private MockJsTemplateRenderer() {}

    public static JsonNode render(JsonNode template) {
        if (template == null) return null;
        if (template.isObject()) {
            ObjectNode result = JsonNodeFactory.instance.objectNode();
            var it = template.fields();
            while (it.hasNext()) {
                var e = it.next();
                String key = e.getKey();
                JsonNode val = e.getValue();
                // 支持 key|count 形式（重复）与 key|min-max 形式（随机数量）
                MockKey parsed = MockKey.parse(key);
                if (parsed.repeat != null) {
                    for (int i = 0; i < parsed.repeat; i++) {
                        result.set(parsed.name, render(val));
                    }
                } else {
                    result.set(parsed.name, render(val));
                }
            }
            return result;
        }
        if (template.isArray()) {
            var arr = JsonNodeFactory.instance.arrayNode();
            for (JsonNode el : template) arr.add(render(el));
            return arr;
        }
        if (template.isTextual()) {
            return renderString(template.asText());
        }
        return template;
    }

    private static JsonNode renderString(String str) {
        Matcher m = DIRECTIVE.matcher(str);
        if (!m.find()) {
            return TextNode.valueOf(str);
        }
        if (m.start() == 0 && m.end() == str.length()) {
            // 整段是一个指令
            return renderDirective(m.group(1), m.group(2));
        }
        // 多段拼接
        StringBuffer sb = new StringBuffer();
        m.reset();
        while (m.find()) {
            sb.append(renderDirective(m.group(1), m.group(2)).asText());
        }
        return TextNode.valueOf(sb.toString());
    }

    private static JsonNode renderDirective(String name, String args) {
        return switch (name) {
            case "string" -> TextNode.valueOf(randomString(5 + ThreadLocalRandom.current().nextInt(5)));
            case "integer" -> JsonNodeFactory.instance.numberNode(ThreadLocalRandom.current().nextInt(1, 10000));
            case "natural" -> JsonNodeFactory.instance.numberNode(ThreadLocalRandom.current().nextInt(0, 1000));
            case "boolean" -> JsonNodeFactory.instance.booleanNode(ThreadLocalRandom.current().nextBoolean());
            case "float" -> JsonNodeFactory.instance.numberNode(ThreadLocalRandom.current().nextDouble() * 1000);
            case "datetime" -> TextNode.valueOf(java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
            case "date" -> TextNode.valueOf(java.time.LocalDate.now().toString());
            case "time" -> TextNode.valueOf(java.time.LocalTime.now().withNano(0).toString());
            case "now" -> TextNode.valueOf(java.time.Instant.now().toString());
            case "timestamp" -> JsonNodeFactory.instance.numberNode(java.time.Instant.now().getEpochSecond());
            case "cname" -> TextNode.valueOf(randomCnName());
            case "name" -> TextNode.valueOf(randomCnName());
            case "ctitle" -> TextNode.valueOf(randomFrom(CN_TITLES));
            case "cparagraph" -> TextNode.valueOf(randomFrom(PARAGRAPHS));
            case "url" -> TextNode.valueOf("https://example.com/" + randomString(8));
            case "ip" -> TextNode.valueOf(randomIp());
            case "email" -> TextNode.valueOf(randomString(8) + "@example.com");
            case "pick" -> {
                if (args == null || args.isBlank()) yield TextNode.valueOf("");
                String[] parts = args.split(",");
                yield TextNode.valueOf(parts[ThreadLocalRandom.current().nextInt(parts.length)].trim());
            }
            default -> TextNode.valueOf(strWithDefault(name, args));
        };
    }

    private static String strWithDefault(String name, String args) {
        // 未识别的指令：返回指令名（含可能的参数）作为字符串，便于调试
        return "@" + name + (args == null ? "" : "(" + args + ")");
    }

    private static String randomString(int len) {
        StringBuilder sb = new StringBuilder(len);
        String chars = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
        for (int i = 0; i < len; i++) {
            sb.append(chars.charAt(ThreadLocalRandom.current().nextInt(chars.length())));
        }
        return sb.toString();
    }

    private static String randomCnName() {
        String family = randomFrom(CN_FAMILY.keySet().toArray(new String[0]));
        String given = randomFrom(CN_GIVEN_NAMES);
        return family + given;
    }

    private static String randomIp() {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        return r.nextInt(1, 255) + "." + r.nextInt(0, 256) + "." + r.nextInt(0, 256) + "." + r.nextInt(1, 255);
    }

    private static <T> T randomFrom(T[] arr) {
        return arr[ThreadLocalRandom.current().nextInt(arr.length)];
    }

    private record MockKey(String name, Integer repeat) {
        static MockKey parse(String raw) {
            int bar = raw.indexOf('|');
            if (bar < 0) return new MockKey(raw, null);
            String name = raw.substring(0, bar);
            String rest = raw.substring(bar + 1);
            try {
                if (rest.contains("-")) {
                    String[] parts = rest.split("-", 2);
                    int min = Integer.parseInt(parts[0].trim());
                    int max = Integer.parseInt(parts[1].trim());
                    return new MockKey(name, min + ThreadLocalRandom.current().nextInt(Math.max(1, max - min + 1)));
                }
                return new MockKey(name, Integer.parseInt(rest.trim()));
            } catch (NumberFormatException e) {
                return new MockKey(name, null);
            }
        }
    }
}
