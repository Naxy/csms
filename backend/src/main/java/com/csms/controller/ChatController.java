package com.csms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.csms.agent.CsmsAgentService;
import com.csms.entity.ChatMessage;
import com.csms.entity.ChatSession;
import com.csms.service.ChatService;
import com.csms.vo.Result;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService chatService;
    private final CsmsAgentService agentService;

    public ChatController(ChatService chatService, CsmsAgentService agentService) {
        this.chatService = chatService;
        this.agentService = agentService;
    }

    /** 获取会话列表（后台管理用） */
    @GetMapping("/sessions")
    public Result<Page<ChatSession>> listSessions(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String status) {
        return Result.ok(chatService.listSessions(page, size, status));
    }

    /** 获取单个会话 */
    @GetMapping("/sessions/{sessionId}")
    public Result<ChatSession> getSession(@PathVariable String sessionId) {
        ChatSession session = chatService.getSessionById(sessionId);
        return session != null ? Result.ok(session) : Result.fail(404, "会话不存在");
    }

    /** 获取会话消息历史 */
    @GetMapping("/sessions/{sessionId}/messages")
    public Result<List<ChatMessage>> getMessages(@PathVariable String sessionId) {
        return Result.ok(chatService.getMessages(sessionId));
    }

    /** 人工接管（后台调用，WebSocket 也有对应事件） */
    @PostMapping("/sessions/{sessionId}/take-over")
    public Result<ChatSession> takeOver(@PathVariable String sessionId,
                                         @RequestBody Map<String, Object> body) {
        Long agentId = Long.valueOf(body.get("agentId").toString());
        String agentName = (String) body.get("agentName");
        ChatSession session = chatService.takeOver(sessionId, agentId, agentName);
        // 清掉该会话的 Agent 实例，避免接管后残留 Agent 继续自动回复
        agentService.removeAgent(sessionId);
        return Result.ok(session);
    }

    /** 释放给 AI */
    @PostMapping("/sessions/{sessionId}/release")
    public Result<ChatSession> releaseToAI(@PathVariable String sessionId) {
        return Result.ok(chatService.releaseToAI(sessionId));
    }

    /** 关闭会话 */
    @PostMapping("/sessions/{sessionId}/close")
    public Result<ChatSession> closeSession(@PathVariable String sessionId) {
        return Result.ok(chatService.closeSession(sessionId));
    }

    /** 标记已读 */
    @PostMapping("/sessions/{sessionId}/read")
    public Result<Void> markRead(@PathVariable String sessionId) {
        chatService.markRead(sessionId);
        return Result.ok();
    }
}
