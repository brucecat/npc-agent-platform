package com.pengcheng.npc.agent;

import com.pengcheng.npc.model.DialogueContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.api.OpenAiApi;

import java.util.List;
import java.util.stream.Collectors;

/**
 * DashScope（通义千问）LLM 客户端 —— OpenAI 兼容模式
 * <p>通过 {@link OpenAiApi} 走 compatible-mode/v1 标准 chat 接口，调用通义千问模型。</p>
 * <p>配置 {@code DASHSCOPE_API_KEY} 后自动启用；调用失败时降级为 Mock 回复，保证链路不中断。</p>
 */
public class DashScopeLlmClient implements LlmClient {

    private static final Logger log = LoggerFactory.getLogger(DashScopeLlmClient.class);

    /** DashScope 域名 */
    private static final String DASHSCOPE_BASE_URL = "https://dashscope.aliyuncs.com";

    /** OpenAI 兼容模式 completions 路径 */
    private static final String COMPATIBLE_COMPLETIONS_PATH = "/compatible-mode/v1/chat/completions";

    private final OpenAiChatModel chatModel;
    private final String model;
    private final MockLlmClient fallback;

    /**
     * @param apiKey DashScope API Key
     * @param model  模型名（默认 qwen-plus）
     */
    public DashScopeLlmClient(String apiKey, String model) {
        this.model = (model == null || model.isBlank()) ? "qwen-plus" : model;
        this.fallback = new MockLlmClient();

        // OpenAI 兼容模式：显式指定 completionsPath，避免 baseUrl 与默认 /v1 路径拼接重复
        OpenAiApi api = OpenAiApi.builder()
                .baseUrl(DASHSCOPE_BASE_URL)
                .apiKey(apiKey)
                .completionsPath(COMPATIBLE_COMPLETIONS_PATH)
                .build();

        this.chatModel = OpenAiChatModel.builder()
                .openAiApi(api)
                .defaultOptions(OpenAiChatOptions.builder()
                        .model(this.model)
                        .temperature(0.7)
                        .topP(0.9)
                        .build())
                .build();
    }

    @Override
    public String generate(DialogueContext context, String systemPrompt) {
        String fullSystem = buildFullSystemPrompt(context, systemPrompt);
        String userContent = context.getPlayerInput();

        try {
            Prompt prompt = new Prompt(List.of(
                    new SystemMessage(fullSystem),
                    new UserMessage(userContent)
            ));
            ChatResponse response = chatModel.call(prompt);
            String text = response.getResult() != null ? response.getResult().getOutput().getText() : null;
            if (text != null && !text.isBlank()) {
                return text.trim();
            }
        } catch (Exception e) {
            log.warn("[DashScopeLlmClient] 调用失败，降级为 Mock 回复: {}", e.getMessage());
        }
        return fallback.generate(context, systemPrompt);
    }

    /**
     * 构建完整系统提示词：人设约束 + 关系 + 世界状态 + 相关记忆 + 世界观事实硬约束
     */
    private String buildFullSystemPrompt(DialogueContext context, String basePrompt) {
        StringBuilder sb = new StringBuilder();
        if (basePrompt != null && !basePrompt.isBlank()) {
            sb.append(basePrompt);
        }
        if (context.getRelationship() != null) {
            sb.append(" 与玩家的关系：信任")
                    .append(context.getRelationship().getTrust())
                    .append("，好感").append(context.getRelationship().getFavor())
                    .append("，敌意").append(context.getRelationship().getHostility())
                    .append("。");
        }
        if (context.getRelevantMemories() != null && !context.getRelevantMemories().isEmpty()) {
            String mem = context.getRelevantMemories().stream()
                    .map(m -> m.getContent())
                    .collect(Collectors.joining("；"));
            sb.append(" 你记得与这位玩家相关的过往：").append(mem).append("。");
        }
        if (context.getWorldFacts() != null && !context.getWorldFacts().isEmpty()) {
            String facts = String.join("；", context.getWorldFacts());
            sb.append(" 世界观事实（仅可引用这些，禁止编造不存在的道具/地点/人物）：").append(facts).append("。");
        }
        sb.append(" 请严格扮演该角色，用符合人设的语言风格，简短自然地回复。");
        return sb.toString();
    }

    @Override
    public boolean isAvailable() {
        return true;
    }

    @Override
    public String modelName() {
        return "dashscope-" + model;
    }
}
