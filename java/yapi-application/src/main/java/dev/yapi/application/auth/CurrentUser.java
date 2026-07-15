package dev.yapi.application.auth;

/**
 * 当前登录用户上下文（线程局部）。Spring Security 在过滤器链中解析 JWT 后写入。
 */
public final class CurrentUser {

    private static final ThreadLocal<CurrentUser.Holder> HOLDER = new ThreadLocal<>();

    private CurrentUser() {}

    public record Holder(long uid, String role, String email) {}

    public static void set(long uid, String role, String email) {
        HOLDER.set(new Holder(uid, role, email));
    }

    public static Holder get() {
        return HOLDER.get();
    }

    public static long requireUid() {
        Holder h = HOLDER.get();
        if (h == null) {
            throw new IllegalStateException("当前线程未绑定登录用户");
        }
        return h.uid();
    }

    public static void clear() {
        HOLDER.remove();
    }
}
