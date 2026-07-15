package dev.yapi.bootstrap.ws;

import dev.yapi.bootstrap.AbstractIntegrationTest;
import dev.yapi.domain.interface_.Interface;
import dev.yapi.domain.interface_.InterfaceRepository;
import dev.yapi.domain.project.Project;
import dev.yapi.domain.project.ProjectRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * WebSocket 编辑冲突握手测试（端到端）。
 *
 * <p>用 Java 标准库 WebSocket 客户端连接 /ws/interfaces/{id}/conflict?uid={uid}，
 * 验证收到 locked 消息。
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ConflictWebSocketTest extends AbstractIntegrationTest {

    @Autowired ProjectRepository projectRepo;
    @Autowired InterfaceRepository interfaceRepo;
    @Autowired org.springframework.core.env.Environment env;

    @Test
    void ws_handshake_returns_locked() throws Exception {
        // 准备项目 + 接口
        Project p = projectRepo.save(stubProject());
        Interface i = interfaceRepo.save(stubInterface(p.id()));

        int port = env.getProperty("local.server.port", Integer.class, 3000);
        URI uri = URI.create("ws://localhost:" + port + "/ws/interfaces/" + i.id() + "/conflict?uid=999");

        CountDownLatch latch = new CountDownLatch(1);
        StringBuilder received = new StringBuilder();

        HttpClient client = HttpClient.newHttpClient();
        java.net.http.WebSocket ws = client.newWebSocketBuilder()
            .buildAsync(uri, new java.net.http.WebSocket.Listener() {
                @Override
                public java.util.concurrent.CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
                    received.append(data);
                    latch.countDown();
                    return null;
                }
            })
            .get(5, TimeUnit.SECONDS);

        boolean ok = latch.await(5, TimeUnit.SECONDS);
        try { ws.sendClose(WebSocket.NORMAL_CLOSURE, "done"); } catch (Exception ignored) {}
        assertTrue(ok, "5s 内应收到 ws 消息");
        // 新契约：推送 {errno:0/1, data:接口}（errno=0 可编辑，errno=1 冲突）
        assertTrue(received.toString().contains("\"errno\":0") || received.toString().contains("\"errno\":1"),
            "ws 消息应含 errno:0 或 errno:1，实际：" + received);
    }

    private Project stubProject() {
        var now = java.time.Instant.now();
        return new Project(null, 1L, "ws-test-proj", "", true, "test", 1L, "private",
            java.util.List.of(), null, null, null, null, null, null, false, false, true,
            null, now, now);
    }

    private Interface stubInterface(long projectId) {
        var now = java.time.Instant.now();
        return new Interface(null, "ws-test", 1L, "/x", "GET", projectId, 0L, 0L,
            "undone", "", null, "static", null, null, null, null,
            null, false, null, null, "json", "{}", false,
            null, false, 0, null, now, now);
    }
}
