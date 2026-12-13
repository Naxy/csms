package com.csms.config;

import io.agentscope.core.model.ModelRegistry;
import io.agentscope.extensions.model.openai.OpenAIChatModel;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;

@Configuration
// mock=false 或未配置时注册真实模型；mock=true 时由 MockModelConfig 注册模拟模型
@ConditionalOnProperty(prefix = "csms.ai", name = "mock", havingValue = "false", matchIfMissing = true)
public class AgentScopeConfig {

    @Value("${csms.ai.base-url}")
    private String baseUrl;

    @Value("${csms.ai.api-key}")
    private String apiKey;

    @Value("${csms.ai.model}")
    private String modelName;

    /**
     * 在 Spring 启动后向 AgentScope ModelRegistry 注册 OpenAI 兼容模型，
     * 其他 Bean 通过 "csms-llm" 名称引用该模型。
     */
    @PostConstruct
    public void registerModel() {
        OpenAIChatModel model = OpenAIChatModel.builder()
                .apiKey(apiKey)
                .modelName(modelName)
                .baseUrl(baseUrl)
                .nativeStructuredOutput(false)
                .nativeStructuredOutputWithTools(false)
                .build();
        ModelRegistry.register("csms-llm", model);
    }
}
