package dev.yapi.web.spa;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * SPA fallback：前端路由（React Router）的 GET 请求 forward 到 index.html。
 *
 * <p>Spring Boot 静态资源默认不把未知路径 forward 到 index.html，浏览器直接访问
 * /login、/group 等会 404 或被 Security 拦截。本 controller 把这些路由 forward 到
 * /index.html，由 React Router 在客户端处理。
 *
 * <p>注意：路径列表与 SecurityConfig 的 SPA permitAll 保持一致。
 */
@Controller
public class SpaController {

    @GetMapping(value = {
        "/login", "/login/**",
        "/group", "/group/**",
        "/project", "/project/**",
        "/user", "/user/**",
        "/follow", "/follow/**",
        "/news", "/news/**",
        "/add-project", "/add-project/**",
        "/interface", "/interface/**"
    })
    public String forward() {
        return "forward:/index.html";
    }
}
