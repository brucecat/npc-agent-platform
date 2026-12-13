package com.pengcheng.npc.agent;

import com.pengcheng.npc.model.DialogueContext;

/**
 * LLM 客户端 —— 可插拔，支持 DashScope / Mock 两种实现
 * <p>参考 LightBot 的 Spring AI + DashScope 接入方式</p>
 */
public interface LlmClient {

    /**
     * 生成 NPC 回复（非流式）
     *
     * @param context 对话上下文
     * @param systemPrompt 系统提示词（含人设、关系、世界状态）
     * @return 回复文本
     */
    String generate(DialogueContext context, String systemPrompt);

    /**
     * 是否可用（Mock 实现始终可用，DashScope 需要 key）
     */
    boolean isAvailable();

    /**
     * 模型名称
     */
    String modelName();
}
