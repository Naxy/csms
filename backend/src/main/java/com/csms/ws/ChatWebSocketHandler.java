package com.csms.ws;

import com.csms.agent.CsmsAgentService;
import com.csms.entity.ChatSession;
import com.csms.service.ChatService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * WebSocket 聊天处理器。
 *
 * 客户端连接时需传 query string: ?sessionId=xxx&userId=xxx&username=xxx
 * 或在第一条消息中携带元信息（type=INIT）。
 *
 * 消息协议（JSON）：
 * 客户端发 → { "type": "CHAT", "content": "..." }
 * 服务端推 → { "type": "CHAT", "role": "AI|USER|AGENT|SYSTEM", "content": "...", "senderName": "..." }
 */
@Component
public class ChatWebSocketHandler extends TextWebSocketHandler {

    private static final Logger log = LoggerFactory.getLogger(ChatWebSocketHandler.class);

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final ChatService chatService;
    private final CsmsAgentService agentService;

    /** sessionId -> WebSocketSession (用户端连接) */
    private final ConcurrentHashMap<String, WebSocketSession> userSessions = new ConcurrentHashMap<>();
    /** sessionId -> WebSocketSession (客服端连接) */
    private final ConcurrentHashMap<String, WebSocketSession> agentSessions = new ConcurrentHashMap<>();
    /** wsSessionId -> ChatSession id */
    private final ConcurrentHashMap<String, String> wsToChat = new ConcurrentHashMap<>();

    public ChatWebSocketHandler(ChatService chatService, CsmsAgentService agentService) {
        this.chatService = chatService;
        this.agentService = agentService;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession ws) {
        log.info("WebSocket connected: {}", ws.getId());
        // 连接建立后等待 INIT 消息
    }

    @Override
    protected void handleTextMessage(WebSocketSession ws, TextMessage message) throws Exception {
        Map<String, Object> payload = objectMapper.readValue(message.getPayload(), Map.class);
        String type = (String) payload.get("type");

        if ("INIT".equals(type)) {
            handleInit(ws, payload);
        } else if ("CHAT".equals(type)) {
            handleChat(ws, payload);
        } else if ("AGENT_CHAT".equals(type)) {
            handleAgentChat(ws, payload);
        } else if ("TAKE_OVER".equals(type)) {
            handleTakeOver(ws, payload);
        } else if ("RELEASE".equals(type)) {
            handleRelease(ws, payload);
        }
    }

    /** 用户端初始化：绑定会话 */
    private void handleInit(WebSocketSession ws, Map<String, Object> payload) throws IOException {
        Long userId = Long.valueOf(payload.get("userId").toString());
        String username = (String) payload.get("username");
        String sessionId = (String) payload.get("sessionId");

        ChatSession chatSession;
        if (sessionId != null && !sessionId.isBlank()) {
            chatSession = chatService.getSessionById(sessionId);
            if (chatSession == null) {
                chatSession = chatService.getOrCreateSession(userId, username);
            }
        } else {
            chatSession = chatService.getOrCreateSession(userId, username);
        }

        wsToChat.put(ws.getId(), chatSession.getId());
        userSessions.put(chatSession.getId(), ws);

        Map<String, Object> resp = Map.of(
                "type", "INIT_OK",
                "sessionId", chatSession.getId(),
                "status", chatSession.getStatus()
        );
        ws.sendMessage(new TextMessage(objectMapper.writeValueAsString(resp)));
        log.info("User {} bound to chat session {}", userId, chatSession.getId());
    }

    /** 用户发送消息 */
    private void handleChat(WebSocketSession ws, Map<String, Object> payload) throws IOException {
        String chatSessionId = wsToChat.get(ws.getId());
        if (chatSessionId == null) {
            sendError(ws, "未初始化，请先发送 INIT 消息");
            return;
        }
        String content = (String) payload.get("content");
        ChatSession session = chatService.getSessionById(chatSessionId);
        if (session == null) return;

        if ("HUMAN_SERVING".equals(session.getStatus())) {
            // 人工接管，保存消息并推给客服
            chatService.saveMessage(chatSessionId, "USER", session.getUserId(),
                    session.getUsername(), content, "TEXT");
            pushToAgent(chatSessionId, "USER", session.getUsername(), content);
            // 同时告知用户消息已转人工，避免前端一直等待 AI 回复
            String agentLabel = session.getAgentName() == null ? "人工客服" : "客服 " + session.getAgentName();
            pushToUser(chatSessionId, "SYSTEM", "系统",
                    "当前为人工服务，您的问题已转给" + agentLabel + "，请稍候");
        } else {
            // AI 处理（同步，实际可改为异步/SSE）
            String aiReply = agentService.chat(chatSessionId, session.getUserId(),
                    session.getUsername(), content);
            if (aiReply != null) {
                pushToUser(chatSessionId, "AI", "小智", aiReply);
            }
        }
    }

    /** 客服发送消息 */
    private void handleAgentChat(WebSocketSession ws, Map<String, Object> payload) throws IOException {
        String chatSessionId = wsToChat.get(ws.getId());
        if (chatSessionId == null) return;
        String content = (String) payload.get("content");
        Long agentId = Long.valueOf(payload.get("agentId").toString());
        String agentName = (String) payload.get("agentName");

        chatService.saveMessage(chatSessionId, "AGENT", agentId, agentName, content, "TEXT");
        pushToUser(chatSessionId, "AGENT", agentName, content);
    }

    /** 客服接管 */
    private void handleTakeOver(WebSocketSession ws, Map<String, Object> payload) throws IOException {
        String chatSessionId = (String) payload.get("sessionId");
        Long agentId = Long.valueOf(payload.get("agentId").toString());
        String agentName = (String) payload.get("agentName");

        chatService.takeOver(chatSessionId, agentId, agentName);
        agentService.removeAgent(chatSessionId);

        wsToChat.put(ws.getId(), chatSessionId);
        agentSessions.put(chatSessionId, ws);

        // 通知用户
        chatService.saveMessage(chatSessionId, "SYSTEM", null, "系统",
                "客服 " + agentName + " 已接入，为您提供服务", "SYSTEM");
        pushToUser(chatSessionId, "SYSTEM", "系统", "客服 " + agentName + " 已接入，为您提供服务");

        Map<String, Object> resp = Map.of("type", "TAKE_OVER_OK", "sessionId", chatSessionId);
        ws.sendMessage(new TextMessage(objectMapper.writeValueAsString(resp)));
        log.info("Agent {} took over session {}", agentName, chatSessionId);
    }

    /** 释放给 AI */
    private void handleRelease(WebSocketSession ws, Map<String, Object> payload) throws IOException {
        String chatSessionId = (String) payload.get("sessionId");
        chatService.releaseToAI(chatSessionId);
        agentSessions.remove(chatSessionId);

        chatService.saveMessage(chatSessionId, "SYSTEM", null, "系统",
                "会话已转回AI客服，请继续描述您的问题", "SYSTEM");
        pushToUser(chatSessionId, "SYSTEM", "系统", "会话已转回AI客服，请继续描述您的问题");
        log.info("Session {} released back to AI", chatSessionId);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession ws, CloseStatus status) {
        String chatSessionId = wsToChat.remove(ws.getId());
        if (chatSessionId != null) {
            userSessions.remove(chatSessionId, ws);
            agentSessions.remove(chatSessionId, ws);
        }
        log.info("WebSocket disconnected: {}", ws.getId());
    }

    // ==================== 推送辅助 ====================

    public void pushToUser(String chatSessionId, String role, String senderName, String content) {
        WebSocketSession ws = userSessions.get(chatSessionId);
        if (ws != null && ws.isOpen()) {
            try {
                Map<String, Object> msg = Map.of(
                        "type", "CHAT",
                        "role", role,
                        "senderName", senderName,
                        "content", content
                );
                ws.sendMessage(new TextMessage(objectMapper.writeValueAsString(msg)));
            } catch (IOException e) {
                log.error("Failed to push message to user session {}", chatSessionId, e);
            }
        }
    }

    public void pushToAgent(String chatSessionId, String role, String senderName, String content) {
        WebSocketSession ws = agentSessions.get(chatSessionId);
        if (ws != null && ws.isOpen()) {
            try {
                Map<String, Object> msg = Map.of(
                        "type", "CHAT",
                        "role", role,
                        "senderName", senderName,
                        "content", content
                );
                ws.sendMessage(new TextMessage(objectMapper.writeValueAsString(msg)));
            } catch (IOException e) {
                log.error("Failed to push message to agent session {}", chatSessionId, e);
            }
        }
    }

    private void sendError(WebSocketSession ws, String message) throws IOException {
        Map<String, Object> msg = Map.of("type", "ERROR", "message", message);
        ws.sendMessage(new TextMessage(objectMapper.writeValueAsString(msg)));
    }
}
