package com.csms.agent;

/**
 * 注入到 AgentScope ToolExecutionContext 的业务上下文。
 * Agent 工具方法可以声明此类型的参数，框架自动注入，不会暴露给 LLM。
 */
public class CsmsToolContext {

    private final String sessionId;
    private final Long userId;
    private final String username;

    public CsmsToolContext(String sessionId, Long userId, String username) {
        this.sessionId = sessionId;
        this.userId = userId;
        this.username = username;
    }

    public String getSessionId() { return sessionId; }
    public Long getUserId()      { return userId; }
    public String getUsername()  { return username; }
}
