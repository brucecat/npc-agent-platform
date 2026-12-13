package com.pengcheng.npc.agent;

import com.pengcheng.npc.action.ActionExecutor;
import com.pengcheng.npc.memory.MemoryManager;
import com.pengcheng.npc.model.*;
import com.pengcheng.npc.persona.PersonaRepository;
import com.pengcheng.npc.persona.WorldKnowledgeBase;
import com.pengcheng.npc.quest.QuestBoundaryController;
import com.pengcheng.npc.relation.RelationshipDecider;
import com.pengcheng.npc.safety.SafetyAgent;
import com.pengcheng.npc.world.WorldStateCompressor;

import java.util.ArrayList;
import java.util.List;

/**
 * NPC Agent 编排器 —— 串起 8 个 Agent 的完整闭环
 * <p>感知 → 意图 → 人设对话 → 关系决策 → 剧情规划 → 行动 → 记忆 → 安全</p>
 */
public class NpcAgentOrchestrator {

    private final WorldStateCompressor worldCompressor;
    private final PersonaRepository personaRepository;
    private final WorldKnowledgeBase knowledgeBase;
    private final RelationshipDecider relationDecider;
    private final MemoryManager memoryManager;
    private final ActionExecutor actionExecutor;
    private final QuestBoundaryController questController;
    private final SafetyAgent safetyAgent;
    private final LlmClient llmClient;
    /** 可选的外部人设提供者（如 Neo4j），内存查不到时兜底 */
    private java.util.function.Function<String, Persona> personaProvider;

    public NpcAgentOrchestrator(LlmClient llmClient) {
        this.worldCompressor = new WorldStateCompressor();
        this.personaRepository = new PersonaRepository();
        this.knowledgeBase = new WorldKnowledgeBase();
        this.relationDecider = new RelationshipDecider();
        this.memoryManager = new MemoryManager();
        this.actionExecutor = new ActionExecutor();
        this.questController = new QuestBoundaryController();
        this.safetyAgent = new SafetyAgent();
        this.llmClient = llmClient;
    }

    /**
     * 设置外部人设提供者（Neo4j 兜底）
     */
    public void setPersonaProvider(java.util.function.Function<String, Persona> provider) {
        this.personaProvider = provider;
    }

    /**
     * 处理一次 NPC 对话（完整闭环）
     */
    public DialogueResult chat(String npcId, String playerId, String playerInput,
                               List<Entity> worldEntities, double[] npcPosition) {
        // 1. 安全 Agent：越权/注入检测
        SafetyAgent.SafetyResult safety = safetyAgent.check(playerInput);
        if (!safety.safe()) {
            return DialogueResult.builder()
                    .reply("（警觉地看着你）" + safety.reason() + "。")
                    .intent("blocked")
                    .refused(true)
                    .refuseReason(safety.reason())
                    .build();
        }

        // 2. 感知 Agent：世界状态压缩
        RelationshipState relation = relationDecider.get(playerId, npcId);
        List<String> relationSummary = new ArrayList<>();
        if (relation != null) {
            relationSummary.add("信任=" + relation.getTrust() + ", 好感=" + relation.getFavor()
                    + ", 敌意=" + relation.getHostility());
        }
        SemanticWorldState worldState = worldCompressor.compress(
                npcId, npcPosition, worldEntities, "主线任务：调查森林异象",
                relationSummary, new ArrayList<>());

        // 3. 人设 Agent：Persona + GraphRAG 世界观检索
        Persona persona = personaRepository.get(npcId);
        if (persona == null && personaProvider != null) {
            // 内存查不到时，从 Neo4j 等外部数据源兜底（村庄村民也能对话）
            persona = personaProvider.apply(npcId);
            if (persona != null) {
                personaRepository.save(persona);
            }
        }
        List<String> worldFacts = knowledgeBase.retrieve(playerInput);

        // 4. 记忆 Agent：检索相关记忆
        List<Memory> memories = memoryManager.retrieve(playerId, npcId, 5);

        // 5. 关系决策 Agent：效用函数计算接受区间
        boolean relationAccept = true;
        if (relation != null && containsRequest(playerInput)) {
            double acceptance = relationDecider.acceptance(relation, detectRequestType(playerInput));
            relationAccept = acceptance >= 0.5;
        }

        // 6. 构建对话上下文
        DialogueContext context = DialogueContext.builder()
                .npcId(npcId)
                .playerId(playerId)
                .playerInput(playerInput)
                .worldState(worldState)
                .persona(persona)
                .relationship(relation)
                .relevantMemories(memories)
                .worldFacts(worldFacts)
                .build();

        // 7. 人设对话 Agent：生成回复（LLM 可插拔）
        String systemPrompt = buildSystemPrompt(context);
        String reply = llmClient.generate(context, systemPrompt);

        // 8. 关系拒绝处理
        if (!relationAccept) {
            reply = "（冷淡地）就凭我们现在的交情，还不行。";
        }

        // 9. 行动 Agent：识别可执行动作
        ActionSchema action = detectAction(playerInput);

        // 10. 记忆 Agent：提取记忆
        memoryManager.remember(playerId, npcId, "event",
                "玩家说：" + playerInput, importanceOf(playerInput), 30);

        return DialogueResult.builder()
                .reply(reply)
                .intent(detectIntent(playerInput))
                .action(action)
                .citedFacts(worldFacts)
                .refused(!relationAccept)
                .refuseReason(relationAccept ? null : "关系不足")
                .build();
    }

    private String buildSystemPrompt(DialogueContext context) {
        StringBuilder sb = new StringBuilder();
        Persona p = context.getPersona();
        if (p != null) {
            sb.append("你是").append(p.getName()).append("，").append(p.getBackground()).append("。");
            sb.append("语言风格：").append(p.getLanguageStyle()).append("。");
            sb.append("价值观：").append(String.join("、", p.getValues())).append("。");
            sb.append("禁忌：").append(String.join("、", p.getTaboos())).append("。");
        }
        if (context.getWorldState() != null) {
            sb.append("当前世界状态：").append(context.getWorldState().getCurrentQuest()).append("。");
        }
        if (context.getRelationship() != null) {
            sb.append("与玩家的关系：信任").append(context.getRelationship().getTrust())
                    .append("，好感").append(context.getRelationship().getFavor()).append("。");
        }
        return sb.toString();
    }

    private boolean containsRequest(String input) {
        return input.contains("任务") || input.contains("交易") || input.contains("送")
                || input.contains("招募") || input.contains("加入") || input.contains("帮我");
    }

    private String detectRequestType(String input) {
        if (input.contains("送") || input.contains("礼物")) return "gift";
        if (input.contains("交易") || input.contains("买") || input.contains("卖")) return "trade";
        if (input.contains("招募") || input.contains("加入")) return "recruit";
        if (input.contains("任务") || input.contains("帮我")) return "quest";
        return "other";
    }

    private String detectIntent(String input) {
        if (input.contains("你好") || input.contains("嗨")) return "greeting";
        if (input.contains("任务") || input.contains("帮我")) return "quest";
        if (input.contains("交易") || input.contains("买") || input.contains("卖")) return "trade";
        if (input.contains("送") || input.contains("礼物")) return "gift";
        return "chat";
    }

    private ActionSchema detectAction(String input) {
        for (ActionSchema schema : actionExecutor.allActions()) {
            if (input.contains(schema.getName())) {
                return schema;
            }
        }
        return null;
    }

    private int importanceOf(String input) {
        if (input.contains("承诺") || input.contains("发誓") || input.contains("秘密")) {
            return 90;
        }
        if (input.contains("任务") || input.contains("帮忙")) {
            return 70;
        }
        return 30;
    }

    // getters for demo/controller
    public PersonaRepository getPersonaRepository() {
        return personaRepository;
    }

    public WorldKnowledgeBase getKnowledgeBase() {
        return knowledgeBase;
    }

    public RelationshipDecider getRelationDecider() {
        return relationDecider;
    }

    public MemoryManager getMemoryManager() {
        return memoryManager;
    }

    public ActionExecutor getActionExecutor() {
        return actionExecutor;
    }

    public QuestBoundaryController getQuestController() {
        return questController;
    }

    public WorldStateCompressor getWorldCompressor() {
        return worldCompressor;
    }

    public LlmClient getLlmClient() {
        return llmClient;
    }
}
