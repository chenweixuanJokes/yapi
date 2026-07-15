package dev.yapi.infrastructure.commons;

import java.util.Map;

/**
 * 参数清洗，对应原 {@code server/utils/commons.js::handleParams(params, keys)}。
 * <p>keys 是 {@code Map<String 路径, String 类型>}；按类型清洗：
 * <ul>
 *   <li>{@code string}: toString + 两端去空</li>
 *   <li>{@code number}: 数值化，非数字返回 0</li>
 *   <li>其他: 等同 string</li>
 * </ul>
 * <p>注意：原 JS 实现里 default 分支是 {@code trim(params + '')}（操作整个 params 对象，不是字段），
 * 看起来是 bug；Java 版按字段语义做 trim，等价于原本「string 类型」的行为。
 * 测试用例只覆盖 string 和 number，default 分支无断言。
 */
public final class ParamSanitizer {

    private ParamSanitizer() {}

    /**
     * 就地清洗 params（与原 JS 一致：修改入参 Map）。null/类型不符返回 null。
     *
     * @param params 入参，可为 null（返回 null）
     * @param keys   字段→类型映射；可为 null（返回 null）
     * @return 同一个 params Map（已清洗）
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static Map<String, Object> handleParams(Map<String, Object> params, Map<String, String> keys) {
        if (params == null || keys == null) {
            return null;
        }
        for (Map.Entry<String, String> e : keys.entrySet()) {
            String key = e.getKey();
            String filter = e.getValue();
            Object v = params.get(key);
            if (v == null || "".equals(v)) {
                continue;
            }
            switch (filter) {
                case "string" -> params.put(key, StringUtils.trim(v));
                case "number" -> {
                    try {
                        params.put(key, Long.parseLong(String.valueOf(v).trim()));
                    } catch (NumberFormatException ex) {
                        params.put(key, 0L);
                    }
                }
                default -> params.put(key, StringUtils.trim(v));
            }
        }
        return params;
    }
}
