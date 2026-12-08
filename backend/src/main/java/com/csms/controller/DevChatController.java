package com.csms.controller;

import com.csms.agent.CsmsAgentService;
import com.csms.entity.ChatSession;
import com.csms.service.ChatService;
import com.csms.vo.Result;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 仅 dev 环境暴露的 HTTP 聊天入口，便于联调脚本直接驱动 Agent（生产仍走 WebSocket）。
 */
@RestController
@RequestMapping("/api/chat")
@Profile("dev")
public class DevChatController {

    private final ChatService chatService;
    private final CsmsAgentService agentService;

    public DevChatController(ChatService chatService, CsmsAgentService agentService) {
        this.chatService = chatService;
        this.agentService = agentService;
    }

    /** body: {"userId":1001,"username":"张三","content":"查询订单 ORD-..."} */
    @PostMapping("/send")
    public Result<Map<String, Object>> send(@RequestBody Map<String, Object> body) {
        Long userId = Long.valueOf(String.valueOf(body.get("userId")));
        String username = String.valueOf(body.get("username"));
        String content = String.valueOf(body.get("content"));
        if (content.isBlank()) return Result.fail(400, "content 不能为空");

        ChatSession session = chatService.getOrCreateSession(userId, username);
        if ("HUMAN_SERVING".equals(session.getStatus())) {
            return Result.fail(409, "会话已由人工接管，AI 暂停回复");
        }
        String reply = agentService.chat(session.getId(), session.getUserId(),
                session.getUsername(), content);
        return Result.ok(Map.of("sessionId", session.getId(), "reply", reply));
    }
}
