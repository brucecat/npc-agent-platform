package com.pengcheng.npc.bootstrap;

import com.pengcheng.npc.agent.LlmClient;
import com.pengcheng.npc.agent.MockLlmClient;
import com.pengcheng.npc.agent.NpcAgentOrchestrator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

/**
 * NPC Agent 平台启动入口
 */
@SpringBootApplication
public class NpcAgentApplication {

    public static void main(String[] args) {
        SpringApplication.run(NpcAgentApplication.class, args);
    }

    @Bean
    public NpcAgentOrchestrator npcAgentOrchestrator(LlmClient llmClient) {
        return new NpcAgentOrchestrator(llmClient);
    }

    /**
     * LLM 客户端：默认 Mock，配置 dashscope.api-key 后走真实 DashScope
     */
    @Bean
    public LlmClient llmClient(@Value("${dashscope.api-key:}") String apiKey) {
        if (apiKey != null && !apiKey.isBlank()) {
            // TODO: 接入 DashScopeLlmClient（参考 LightBot 的 Spring AI DashScope）
            // 这里先返回 Mock，保留接口便于后续接入
            return new MockLlmClient();
        }
        return new MockLlmClient();
    }
}
