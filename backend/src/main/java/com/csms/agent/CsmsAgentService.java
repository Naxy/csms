package com.csms.agent;

import com.csms.service.ChatService;
import io.agentscope.core.ReActAgent;
import io.agentscope.core.message.Msg;
import io.agentscope.core.message.MsgRole;
import io.agentscope.core.model.ModelRegistry;
import io.agentscope.core.tool.Toolkit;
import io.agentscope.core.tool.ToolExecutionContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.concurrent.ConcurrentHashMap;

/**
 * AI 客服 Agent 服务。
 *
 * ReActAgent 在 2.0 中是无状态的——对话历史由 AgentState 管理，
 * AgentState 以 (userId, sessionId) 为 key，默认用内存存储。
 * 每个会话共用同一个 Builder 构建的 ReActAgent 实例，
 * 通过 RuntimeContext 携带 sessionId 实现多轮记忆隔离。
 */
@Service
public class CsmsAgentService {

    private static final Logger log = LoggerFactory.getLogger(CsmsAgentService.class);

    private static final String SYSTEM_PROMPT = """
            你是一名专业的电商客服助手，名叫"小智"。你友善、耐心、专业。
            
            你可以帮助用户完成以下操作：
            1. 查询订单状态和详情（使用 query_order_by_no 或 query_order_by_id）
            2. 查询物流信息（使用 query_logistics）
            3. 申请退款（使用 apply_refund）
            4. 创建客服工单（使用 create_ticket）
            
            注意事项：
            - 操作前请先确认必要信息（如订单编号）
            - 退款申请前向用户确认退款原因
            - 遇到无法处理的复杂问题，建议创建工单或告知用户稍后会有人工客服跟进
            - 保持回复简洁专业，不超过 200 字
            """;

    private final CsmsTools csmsTools;
    private final ChatService chatService;

    /** sessionId -> ReActAgent（每个会话独立实例以隔离 ToolExecutionContext） */
    private final ConcurrentHashMap<String, ReActAgent> agentPool = new ConcurrentHashMap<>();

    public CsmsAgentService(CsmsTools csmsTools, ChatService chatService) {
        this.csmsTools = csmsTools;
        this.chatService = chatService;
    }

    /**
     * 处理用户消息，返回 AI 回复。
     * 仅在会话处于 AI_SERVING 状态时调用。
     */
    public String chat(String sessionId, Long userId, String username, String userMessage) {
        // 保存用户消息
        chatService.saveMessage(sessionId, "USER", userId, username, userMessage, "TEXT");

        ReActAgent agent = agentPool.computeIfAbsent(sessionId,
                id -> buildAgent(id, userId, username));

        try {
            Msg userMsg = Msg.builder()
                    .role(MsgRole.USER)
                    .textContent(userMessage)
                    .build();
            Msg response = agent.call(userMsg).block();
            String replyText = response != null ? response.getTextContent()
                    : "抱歉，我暂时无法处理您的请求，请稍后再试。";

            // 保存 AI 回复
            chatService.saveMessage(sessionId, "AI", null, "小智", replyText, "TEXT");
            return replyText;
        } catch (Exception e) {
            log.error("Agent call failed for session {}", sessionId, e);
            String errorReply = "抱歉，系统繁忙，请稍后再试。如需紧急帮助，请联系人工客服。";
            chatService.saveMessage(sessionId, "AI", null, "小智", errorReply, "TEXT");
            return errorReply;
        }
    }

    /** 人工接管时移除 Agent 实例（释放内存，并保证接管后 AI 不再响应） */
    public void removeAgent(String sessionId) {
        ReActAgent removed = agentPool.remove(sessionId);
        if (removed != null) {
            removed.close();
        }
        log.info("Agent removed for session {}", sessionId);
    }

    /** 构建 ReActAgent，每个会话独立实例以隔离 ToolExecutionContext */
    private ReActAgent buildAgent(String sessionId, Long userId, String username) {
        Toolkit toolkit = new Toolkit();
        toolkit.registerTool(csmsTools);

        // CsmsToolContext 通过 ToolExecutionContext 自动注入，不暴露给 LLM
        CsmsToolContext toolCtx = new CsmsToolContext(sessionId, userId, username);
        ToolExecutionContext executionCtx = ToolExecutionContext.builder()
                .register(toolCtx)
                .build();

        return ReActAgent.builder()
                .name("csms-agent-" + sessionId)
                .sysPrompt(SYSTEM_PROMPT)
                .model(ModelRegistry.resolve("csms-llm"))
                .toolkit(toolkit)
                .toolExecutionContext(executionCtx)
                .defaultSessionId(sessionId)
                .maxIters(5)
                .build();
    }
}
