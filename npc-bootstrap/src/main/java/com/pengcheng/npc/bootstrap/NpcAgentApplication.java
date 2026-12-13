package com.pengcheng.npc.bootstrap;

import com.pengcheng.npc.agent.DashScopeLlmClient;
import com.pengcheng.npc.agent.LlmClient;
import com.pengcheng.npc.agent.MockLlmClient;
import com.pengcheng.npc.agent.NpcAgentOrchestrator;
import com.pengcheng.npc.bootstrap.service.Neo4jGraphService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

/**
 * NPC Agent 平台启动入口
 * <p>真实 LLM 由 {@link DashScopeLlmClient} 手动构建，因此显式排除 DashScope 自动配置，
 * 避免其 Agent/Embedding 等 Bean 因缺 key 而启动失败（注解级 exclude 不受命令行参数覆盖）。</p>
 */
@SpringBootApplication(exclude = {
        com.alibaba.cloud.ai.autoconfigure.dashscope.DashScopeAgentAutoConfiguration.class,
        com.alibaba.cloud.ai.autoconfigure.dashscope.DashScopeChatAutoConfiguration.class,
        com.alibaba.cloud.ai.autoconfigure.dashscope.DashScopeEmbeddingAutoConfiguration.class,
        com.alibaba.cloud.ai.autoconfigure.dashscope.DashScopeRerankAutoConfiguration.class,
        com.alibaba.cloud.ai.autoconfigure.dashscope.DashScopeImageAutoConfiguration.class,
        com.alibaba.cloud.ai.autoconfigure.dashscope.DashScopeVideoAutoConfiguration.class,
        com.alibaba.cloud.ai.autoconfigure.dashscope.DashScopeAudioTranscriptionAutoConfiguration.class,
        com.alibaba.cloud.ai.autoconfigure.dashscope.DashScopeAudioSpeechAutoConfiguration.class,
        com.alibaba.cloud.ai.autoconfigure.dashscope.DashScopeAsyncToolCallingManagerAutoConfiguration.class
})
public class NpcAgentApplication {

    private static final Logger log = LoggerFactory.getLogger(NpcAgentApplication.class);

    public static void main(String[] args) {
        SpringApplication.run(NpcAgentApplication.class, args);
    }

    @Bean
    public NpcAgentOrchestrator npcAgentOrchestrator(LlmClient llmClient,
                                                     Neo4jGraphService neo4jGraphService) {
        NpcAgentOrchestrator orchestrator = new NpcAgentOrchestrator(llmClient);
        // 统一数据源：内存查不到人设时，从 Neo4j 兜底（村庄村民也能对话）
        orchestrator.setPersonaProvider(neo4jGraphService::findPersona);
        return orchestrator;
    }

    /**
     * LLM 客户端：配置 DASHSCOPE_API_KEY 后走真实 DashScope（OpenAI 兼容模式），否则 Mock 兜底。
     */
    @Bean
    public LlmClient llmClient(@Value("${dashscope.api-key:}") String apiKey,
                               @Value("${dashscope.model:qwen-plus}") String model) {
        if (apiKey != null && !apiKey.isBlank()) {
            log.info("[NPC] 启用真实 LLM：DashScope（模型={}）", model);
            return new DashScopeLlmClient(apiKey, model);
        }
        log.info("[NPC] 未配置 DASHSCOPE_API_KEY，使用 Mock LLM 兜底");
        return new MockLlmClient();
    }
}
