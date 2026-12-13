package com.pengcheng.npc.bootstrap.config;

import com.pengcheng.npc.agent.NpcAgentOrchestrator;
import com.pengcheng.npc.model.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * 演示数据初始化器 —— 注册 NPC 人设、世界观、关系、动作、剧情
 */
@Component
public class NpcDemoDataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(NpcDemoDataInitializer.class);

    private final NpcAgentOrchestrator orchestrator;

    public NpcDemoDataInitializer(NpcAgentOrchestrator orchestrator) {
        this.orchestrator = orchestrator;
    }

    @Override
    public void run(String... args) {
        registerPersonas();
        registerWorldKnowledge();
        registerRelations();
        registerActions();
        registerQuestGraph();
        log.info("[NPC] 演示数据初始化完成");
    }

    private void registerPersonas() {
        Persona guard = Persona.builder()
                .npcId("npc-guard")
                .name("守卫队长·铁木")
                .background("东境哨所的守卫队长，沉默寡言，重情重义，曾参与过三年前的边境之战")
                .languageStyle("简洁、克制、偶尔带点军人的直接")
                .values(List.of("忠诚", "荣誉", "守护"))
                .taboos(List.of("背叛", "懦弱", "伤害平民"))
                .faction("东境军团")
                .timeline(List.of("三年前边境之战", "半年前升任队长"))
                .build();
        orchestrator.getPersonaRepository().save(guard);

        Persona merchant = Persona.builder()
                .npcId("npc-merchant")
                .name("行商·贾三")
                .background("走南闯北的行商，消息灵通，精于算计但守信")
                .languageStyle("圆滑、热情、爱讨价还价")
                .values(List.of("诚信", "利益"))
                .taboos(List.of("亏本买卖", "失信"))
                .faction("中立")
                .timeline(List.of("十年前开始行商", "去年在森林遇险被铁木所救"))
                .build();
        orchestrator.getPersonaRepository().save(merchant);
    }

    private void registerWorldKnowledge() {
        var kb = orchestrator.getKnowledgeBase();
        kb.addFact("东边森林", "东边森林最近有异象，野兽变得狂躁。");
        kb.addFact("边境之战", "三年前边境之战，铁木所在的军团损失惨重。");
        kb.addFact("森林异象", "森林深处出现了一种散发黑雾的矿石。");
        kb.addFact("贾三遇险", "行商贾三去年在森林遇险，被铁木救下。");
    }

    private void registerRelations() {
        orchestrator.getRelationDecider().save(RelationshipState.builder()
                .playerId("player-1").npcId("npc-guard")
                .trust(30).favor(20).hostility(0).interest(10)
                .promises(List.of()).build());

        orchestrator.getRelationDecider().save(RelationshipState.builder()
                .playerId("player-1").npcId("npc-merchant")
                .trust(50).favor(40).hostility(0).interest(60)
                .promises(List.of("下次带好货给他")).build());
    }

    private void registerActions() {
        var executor = orchestrator.getActionExecutor();
        executor.registerAction(ActionSchema.builder()
                .actionType("move").name("移动")
                .preconditions(Map.of("distance", "50"))
                .sideEffects(Map.of("position", "改变"))
                .cooldownMs(1000).build());
        executor.registerAction(ActionSchema.builder()
                .actionType("follow").name("跟随")
                .preconditions(Map.of("distance", "20"))
                .sideEffects(Map.of("position", "跟随"))
                .cooldownMs(500).build());
        executor.registerAction(ActionSchema.builder()
                .actionType("heal").name("治疗")
                .preconditions(Map.of("distance", "10", "permission", "ally"))
                .sideEffects(Map.of("hp", "恢复"))
                .cooldownMs(5000).build());
        executor.registerAction(ActionSchema.builder()
                .actionType("trade").name("交易")
                .preconditions(Map.of("distance", "10"))
                .sideEffects(Map.of("item", "交换"))
                .cooldownMs(0).build());
    }

    private void registerQuestGraph() {
        var controller = orchestrator.getQuestController();
        controller.addNode(QuestNode.builder()
                .nodeId("q1").nodeType("must").description("调查森林异象（主线）")
                .nextNodeIds(List.of("q2")).build());
        controller.addNode(QuestNode.builder()
                .nodeId("q2").nodeType("optional").description("寻找黑雾矿石来源（可分支）")
                .nextNodeIds(List.of("q3")).build());
        controller.addNode(QuestNode.builder()
                .nodeId("q3").nodeType("forbidden").description("主线结局（禁止改变）")
                .nextNodeIds(List.of()).build());
    }
}
