package dev.yapi.infrastructure.ws;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import dev.yapi.domain.interface_.Interface;
import dev.yapi.domain.interface_.InterfaceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;

/**
 * 编辑冲突 WebSocket。对应原 {@code server/websocket.js} + interfaceController.solveConflict。
 *
 * <p>endpoint：{@code /ws/interfaces/{id}/conflict}
 *
 * <p>语义：
 * <ul>
 *   <li>连接：检查 edit_uid，非 0 且非当前用户 → 推送 conflict 消息；否则置 edit_uid = 当前用户</li>
 *   <li>断开：edit_uid = 0</li>
 *   <li>实现：内存 {@code ConcurrentHashMap<interfaceId, Set<Session>>}</li>
 * </ul>
 */
@Configuration
@EnableWebSocket
public class ConflictWebSocketConfig implements WebSocketConfigurer {

    private static final Logger LOG = LoggerFactory.getLogger(ConflictWebSocketConfig.class);

    private final InterfaceRepository interfaceRepo;
    private final ObjectMapper objectMapper;

    public ConflictWebSocketConfig(InterfaceRepository interfaceRepo) {
        this.interfaceRepo = interfaceRepo;
        // WebSocket 推送用 snake_case（前端老代码读 req_query / project_id 等）
        this.objectMapper = new ObjectMapper().setPropertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE);
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(new ConflictHandler(interfaceRepo, objectMapper), "/ws/interfaces/{id}/conflict")
            .setAllowedOrigins("*");
    }

    static class ConflictHandler extends TextWebSocketHandler {

        private static final Map<Long, CopyOnWriteArraySet<WebSocketSession>> SESSIONS = new ConcurrentHashMap<>();
        private final InterfaceRepository interfaceRepo;
        private final ObjectMapper objectMapper;

        ConflictHandler(InterfaceRepository interfaceRepo, ObjectMapper objectMapper) {
            this.interfaceRepo = interfaceRepo;
            this.objectMapper = objectMapper;
        }

        @Override
        public void afterConnectionEstablished(WebSocketSession session) throws Exception {
            long interfaceId = extractId(session);
            long uid = extractUid(session);
            SESSIONS.computeIfAbsent(interfaceId, k -> new CopyOnWriteArraySet<>()).add(session);

            Interface i = interfaceRepo.findById(interfaceId).orElse(null);
            if (i != null && i.editUid() != null && i.editUid() != 0 && i.editUid() != uid) {
                // 已有人在编辑 -> 推送 conflict（errno=1，前端进入冲突态）
                session.sendMessage(new TextMessage(pushMessage(1, i)));
            } else if (i != null) {
                interfaceRepo.updateEditUid(interfaceId, uid);
                // 可编辑 -> 推送 errno=0 + 接口数据（前端 status=1 渲染编辑表单）
                session.sendMessage(new TextMessage(pushMessage(0, i)));
                broadcast(interfaceId, "{\"type\":\"user_join\",\"uid\":" + uid + "}", session);
            }
        }

        /** 构造前端期望的 {errno, data:接口} 消息（snake_case）。 */
        private String pushMessage(int errno, Interface i) {
            try {
                String data = objectMapper.writeValueAsString(i);
                return "{\"errno\":" + errno + ",\"data\":" + data + "}";
            } catch (Exception e) {
                return "{\"errno\":" + errno + ",\"data\":null}";
            }
        }

        @Override
        public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
            long interfaceId = extractId(session);
            long uid = extractUid(session);
            CopyOnWriteArraySet<WebSocketSession> sessions = SESSIONS.get(interfaceId);
            if (sessions != null) {
                sessions.remove(session);
                if (sessions.isEmpty()) {
                    SESSIONS.remove(interfaceId);
                    interfaceRepo.updateEditUid(interfaceId, 0);
                    LOG.debug("Interface {} released (last user disconnected)", interfaceId);
                }
            }
        }

        @Override
        protected void handleTextMessage(WebSocketSession session, TextMessage message) {
            // 当前不处理入站消息（仅推送）
        }

        private void broadcast(long interfaceId, String msg, WebSocketSession exclude) {
            CopyOnWriteArraySet<WebSocketSession> sessions = SESSIONS.get(interfaceId);
            if (sessions == null) return;
            for (WebSocketSession s : sessions) {
                if (s.isOpen() && !s.getId().equals(exclude == null ? "" : exclude.getId())) {
                    try { s.sendMessage(new TextMessage(msg)); } catch (IOException ignored) {}
                }
            }
        }

        private long extractId(WebSocketSession session) {
            String[] parts = session.getUri().getPath().split("/");
            return Long.parseLong(parts[parts.length - 2]);
        }

        private long extractUid(WebSocketSession session) {
            String q = session.getUri().getQuery();
            if (q == null) return 0;
            for (String kv : q.split("&")) {
                String[] parts = kv.split("=", 2);
                if ("uid".equals(parts[0])) {
                    try { return Long.parseLong(parts[1]); } catch (NumberFormatException e) { return 0; }
                }
            }
            return 0;
        }
    }
}
