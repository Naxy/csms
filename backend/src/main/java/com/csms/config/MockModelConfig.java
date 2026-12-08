package com.csms.config;

import com.csms.agent.MockChatModel;
import io.agentscope.core.model.ModelRegistry;
import jakarta.annotation.PostConstruct;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;

/**
 * dev 模拟模型配置：csms.ai.mock=true 时注册本地 MockChatModel。
 * 与 AgentScopeConfig 互斥，注册名相同，CsmsAgentService 无需改动。
 */
@Configuration
@ConditionalOnProperty(prefix = "csms.ai", name = "mock", havingValue = "true")
public class MockModelConfig {

    @PostConstruct
    public void registerMockModel() {
        ModelRegistry.register("csms-llm", new MockChatModel());
    }
}
