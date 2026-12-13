package com.pengcheng.npc.agent;

import com.pengcheng.npc.model.DialogueContext;

import java.util.List;
import java.util.Random;

/**
 * Mock LLM 客户端 —— 用规则 + 模板生成回复，保证无外部依赖也能跑通全链路
 * <p>真实接入 DashScope 时替换为 DashScopeLlmClient</p>
 */
public class MockLlmClient implements LlmClient {

    private final Random random = new Random();

    @Override
    public String generate(DialogueContext context, String systemPrompt) {
        String input = context.getPlayerInput();
        String npcName = context.getPersona() != null ? context.getPersona().getName() : "NPC";

        // 简单意图识别（感知 Agent 的 Mock 实现）
        String intent = detectIntent(input);

        // 根据意图生成回复
        List<String> replies = switch (intent) {
            case "greeting" -> List.of(
                    "你好，旅行者。我是" + npcName + "，有什么可以帮你的吗？",
                    "哦，是你啊。欢迎来到我的营地。",
                    "（抬头看了看你）" + npcName + "在此，说吧。"
            );
            case "quest" -> List.of(
                    "你来得正好，我正需要人手。东边的森林最近不太平。",
                    "有个任务，不知道你有没有兴趣。报酬不会少你的。",
                    "这事说来话长，你先坐下来听我说。"
            );
            case "trade" -> List.of(
                    "想交易？让我看看你的东西。",
                    "（打量着你）你有什么好货？",
                    "买卖可以，但要公平。"
            );
            case "gift" -> List.of(
                    "（接过礼物）这...谢谢你的好意。",
                    "无功不受禄，不过...这份心意我收下了。",
                    "（有些意外）为什么给我这个？"
            );
            default -> List.of(
                    "嗯，我在听。",
                    "（若有所思）继续说。",
                    "这件事...容我想想。"
            );
        };

        String reply = replies.get(random.nextInt(replies.size()));

        // 附加世界观事实引用（人设 Agent 的约束：未检索到的道具/地点/人物禁止进入正式回复）
        if (context.getWorldFacts() != null && !context.getWorldFacts().isEmpty()) {
            String fact = context.getWorldFacts().get(random.nextInt(context.getWorldFacts().size()));
            reply += "（" + fact + "）";
        }

        return reply;
    }

    private String detectIntent(String input) {
        if (input.contains("你好") || input.contains("嗨") || input.contains("hello") || input.contains("在吗")) {
            return "greeting";
        }
        if (input.contains("任务") || input.contains("帮忙") || input.contains("委托")) {
            return "quest";
        }
        if (input.contains("交易") || input.contains("买") || input.contains("卖") || input.contains("换")) {
            return "trade";
        }
        if (input.contains("送") || input.contains("礼物") || input.contains("给你")) {
            return "gift";
        }
        return "other";
    }

    @Override
    public boolean isAvailable() {
        return true;
    }

    @Override
    public String modelName() {
        return "mock-rule-based";
    }
}
