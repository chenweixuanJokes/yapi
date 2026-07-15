package dev.yapi.api.common;

/**
 * 业务错误码枚举（与 Problem Details 的 {@code code} 字段对应）。
 * <p>命名约定：{@code DOMAIN_REASON}，全大写下划线分隔。
 */
public enum ErrorCode {

    // —— 鉴权类（401）——
    AUTH_REQUIRED("AUTH_REQUIRED", "未登录或登录态已过期", 401),
    AUTH_FAILED("AUTH_FAILED", "账号或密码错误", 401),
    AUTH_TOKEN_INVALID("AUTH_TOKEN_INVALID", "JWT 无效或已过期", 401),
    AUTH_PERMISSION_DENIED("AUTH_PERMISSION_DENIED", "权限不足", 403),

    // —— 资源类（403/404）——
    NOT_FOUND("NOT_FOUND", "资源不存在", 404),
    ALREADY_EXISTS("ALREADY_EXISTS", "资源已存在", 409),
    FORBIDDEN("FORBIDDEN", "禁止操作", 403),

    // —— 参数校验类（400）——
    VALIDATION_FAILED("VALIDATION_FAILED", "参数校验失败", 400),
    BAD_REQUEST("BAD_REQUEST", "请求格式错误", 400),

    // —— 业务冲突类（409）——
    STATE_CONFLICT("STATE_CONFLICT", "状态冲突", 409),
    EDIT_CONFLICT("EDIT_CONFLICT", "接口正在被他人编辑", 409),

    // —— 系统类（500）——
    INTERNAL_ERROR("INTERNAL_ERROR", "服务器内部错误", 500),
    SERVICE_UNAVAILABLE("SERVICE_UNAVAILABLE", "服务暂不可用", 503),

    // —— 安装类 ——
    INSTALL_REQUIRED("INSTALL_REQUIRED", "系统尚未安装", 503),
    ALREADY_INSTALLED("ALREADY_INSTALLED", "系统已安装", 409),

    // —— Mock 类 ——
    MOCK_NO_MATCH("MOCK_NO_MATCH", "未找到匹配的 mock 接口", 404),
    MOCK_SCRIPT_DISABLED("MOCK_SCRIPT_DISABLED", "项目级 mock 脚本被禁用", 503),

    // —— Open API ——
    OPEN_TOKEN_INVALID("OPEN_TOKEN_INVALID", "项目 token 无效", 401);

    private final String code;
    private final String defaultTitle;
    private final int httpStatus;

    ErrorCode(String code, String defaultTitle, int httpStatus) {
        this.code = code;
        this.defaultTitle = defaultTitle;
        this.httpStatus = httpStatus;
    }

    public String code() {
        return code;
    }

    public String defaultTitle() {
        return defaultTitle;
    }

    public int httpStatus() {
        return httpStatus;
    }
}
