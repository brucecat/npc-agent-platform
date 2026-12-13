package com.pengcheng.npc.bootstrap.config;

import com.pengcheng.npc.agent.NpcAgentOrchestrator;
import com.pengcheng.npc.bootstrap.service.Neo4jGraphService;
import com.pengcheng.npc.bootstrap.service.WorldService;
import com.pengcheng.npc.model.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * 演示数据初始化器 —— 注册完整世界观「霜铁城」：人设、知识库、势力、地点、关系、动作、剧情
 * <p>人设与动作同时写入 Neo4j（统一数据源），内存 PersonaRepository 作为运行时缓存</p>
 */
@Component
public class NpcDemoDataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(NpcDemoDataInitializer.class);

    private final NpcAgentOrchestrator orchestrator;
    private final WorldService worldService;
    private final Neo4jGraphService neo4jGraphService;

    public NpcDemoDataInitializer(NpcAgentOrchestrator orchestrator, WorldService worldService,
                                  Neo4jGraphService neo4jGraphService) {
        this.orchestrator = orchestrator;
        this.worldService = worldService;
        this.neo4jGraphService = neo4jGraphService;
    }

    @Override
    public void run(String... args) {
        registerStory();
        registerFactions();
        registerLocations();
        registerPersonas();
        registerWorldKnowledge();
        registerRelations();
        registerActions();
        registerQuestGraph();
        registerInitialEvents();
        log.info("[NPC] 演示数据初始化完成（世界观：霜铁城）");
    }

    private void registerStory() {
        WorldStory story = WorldStory.builder()
                .worldName("霜铁城")
                .subtitle("王国东境的最后一道防线")
                .prologue("三年前，边境之战几乎吞噬了整支东境军团。如今，霜铁城在黑雾矿石的阴影下勉强维持着和平。"
                        + "而你，一个远方来的旅行者，正踏入这座风雪与阴谋交织的边城。")
                .chapters(List.of(
                        StoryChapter.builder().timeLabel("三年前")
                                .title("边境之战")
                                .content("王国东境与北境蛮族爆发大战。铁木所在的东境军团在霜铁隘口被围，"
                                        + "十不存一。铁木在尸山血海中背出了尚是少年的贾三，从此两人结下生死之交。")
                                .build(),
                        StoryChapter.builder().timeLabel("半年前")
                                .title("升任队长")
                                .content("铁木因战功与忠诚被擢升为守卫队长，驻守东境哨所。他愈发沉默，"
                                        + "把守城的责任看得比命还重。")
                                .build(),
                        StoryChapter.builder().timeLabel("一个月前")
                                .title("森林异象")
                                .content("东边森林的野兽开始狂躁，草木枯萎。猎人在森林深处发现了一种散发黑雾的矿石，"
                                        + "触之者会梦见无边的黑暗。异象迅速传遍全城，各方势力开始暗中行动。")
                                .build(),
                        StoryChapter.builder().timeLabel("如今")
                                .title("暗流涌动")
                                .content("商会想独占矿石牟利，军团要查明真相守护百姓，教会则视矿石为异端圣物。"
                                        + "而你，恰好在这个时刻来到了霜铁城。")
                                .build()
                ))
                .build();
        worldService.setStory(story);
    }

    private void registerFactions() {
        worldService.registerFaction(Faction.builder()
                .factionId("legion").name("东境军团").motto("荣誉即吾命")
                .description("守护王国东境的军队，三年前边境之战后元气大伤，但仍坚守哨所。")
                .leaderNpcId("npc-guard").rivals(List.of("cult")).build());

        worldService.registerFaction(Faction.builder()
                .factionId("guild").name("行商公会").motto("货通天下")
                .description("穿梭于诸城的行商组织，消息灵通，精于算计，最看重契约与利益。")
                .leaderNpcId("npc-merchant").rivals(List.of()).build());

        worldService.registerFaction(Faction.builder()
                .factionId("cult").name("圣光教会").motto("以光驱暗")
                .description("遍布王国的宗教势力，视黑雾矿石为异端圣物，暗中调查其来源。")
                .leaderNpcId("npc-priest").rivals(List.of("legion")).build());
    }

    private void registerLocations() {
        worldService.registerLocation(Location.builder()
                .locationId("loc-city").name("霜铁城").type("city").x(50).y(50)
                .description("王国东境重镇，风雪常年不断，城墙高耸。").faction("legion").build());
        worldService.registerLocation(Location.builder()
                .locationId("loc-outpost").name("东境哨所").type("camp").x(30).y(55)
                .description("铁木驻守的哨所，扼守通往森林的要道。").faction("legion").build());
        worldService.registerLocation(Location.builder()
                .locationId("loc-forest").name("东边森林").type("forest").x(78).y(30)
                .description("野兽狂躁、草木枯萎，深处有黑雾矿石。").faction("").build());
        worldService.registerLocation(Location.builder()
                .locationId("loc-mine").name("黑雾矿脉").type("mine").x(88).y(18)
                .description("散出黑雾的矿石源头，被各方势力觊觎。").faction("").build());
        worldService.registerLocation(Location.builder()
                .locationId("loc-inn").name("霜铁酒馆").type("inn").x(55).y(62)
                .description("旅人与佣兵聚集的地方，消息的集散地。").faction("guild").build());
        worldService.registerLocation(Location.builder()
                .locationId("loc-temple").name("圣光教堂").type("temple").x(42).y(40)
                .description("教会在城中的据点，灯火昼夜不熄。").faction("cult").build());
        worldService.registerLocation(Location.builder()
                .locationId("loc-market").name("南门集市").type("market").x(62).y(68)
                .description("商贩云集，贾三的商队常在此停靠。").faction("guild").build());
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

        Persona innkeeper = Persona.builder()
                .npcId("npc-innkeeper")
                .name("酒馆老板·老烟斗")
                .background("霜铁酒馆的老板，见多识广，最会讲故事，也最会听故事。酒馆里没有他不知道的秘密")
                .languageStyle("市井、风趣、爱卖关子")
                .values(List.of("消息", "热闹", "一碗热酒"))
                .taboos(List.of("赊账不还", "砸他的场子"))
                .faction("中立")
                .timeline(List.of("开了二十年酒馆", "认识城里每一个常客"))
                .build();
        orchestrator.getPersonaRepository().save(innkeeper);

        Persona healer = Persona.builder()
                .npcId("npc-healer")
                .name("医师·白芷")
                .background("哨所的医师，通晓草药，温柔而有原则。正在研究黑雾矿石对野兽的影响")
                .languageStyle("温和、专业、关切")
                .values(List.of("医者仁心", "真相"))
                .taboos(List.of("见死不救", "伪造药方"))
                .faction("东境军团")
                .timeline(List.of("三年前随军救治伤员", "一个月前开始研究矿石"))
                .build();
        orchestrator.getPersonaRepository().save(healer);

        Persona priest = Persona.builder()
                .npcId("npc-priest")
                .name("教会使者·洛伦")
                .background("圣光教会的年轻使者，表面虔诚温和，实则受命调查黑雾矿石是否为异端圣物")
                .languageStyle("庄重、迂回、话里有话")
                .values(List.of("信仰", "秩序"))
                .taboos(List.of("亵渎", "异端"))
                .faction("圣光教会")
                .timeline(List.of("三个月前被派往霜铁城", "暗中调查矿石来源"))
                .build();
        orchestrator.getPersonaRepository().save(priest);

        Persona scout = Persona.builder()
                .npcId("npc-scout")
                .name("斥候·飞羽")
                .background("军团的年轻斥候，脚程极快，最熟悉森林的地形。性格爽朗，崇拜队长铁木")
                .languageStyle("轻快、直率、偶尔冒失")
                .values(List.of("勇敢", "同伴", "速度"))
                .taboos(List.of("抛下同伴", "迷路"))
                .faction("东境军团")
                .timeline(List.of("一年前入伍", "多次深入森林侦察"))
                .build();
        orchestrator.getPersonaRepository().save(scout);

        Persona fortune = Persona.builder()
                .npcId("npc-fortune")
                .name("占卜师·星落")
                .background("游历的占卜师，神秘莫测，据说能听见黑雾的低语。她对矿石的来历知道得比谁都多")
                .languageStyle("玄妙、隐喻、似真似幻")
                .values(List.of("命运", "平衡"))
                .taboos(List.of("泄露天机", "说谎"))
                .faction("中立")
                .timeline(List.of("多年前预见边境之战", "追逐黑雾来到霜铁城"))
                .build();
        orchestrator.getPersonaRepository().save(fortune);

        // 统一数据源：将全部霜铁城人设同步写入 Neo4j（供管理台编辑 + 对话兜底）
        try {
            for (Persona p : orchestrator.getPersonaRepository().all()) {
                neo4jGraphService.upsertPersona(p);
            }
        } catch (Exception e) {
            log.warn("[NPC] 人设同步到 Neo4j 失败（不影响内存运行）：{}", e.getMessage());
        }
    }

    private void registerWorldKnowledge() {
        var kb = orchestrator.getKnowledgeBase();
        kb.addFact("东边森林", "东边森林最近有异象，野兽变得狂躁，草木枯萎。");
        kb.addFact("边境之战", "三年前边境之战，铁木所在的军团在霜铁隘口损失惨重。");
        kb.addFact("森林异象", "森林深处出现了一种散发黑雾的矿石，触之会梦见无边黑暗。");
        kb.addFact("黑雾矿石", "黑雾矿石来历不明，商会想独占牟利，军团要查明真相，教会视其为异端圣物。");
        kb.addFact("贾三遇险", "行商贾三去年在森林遇险，被铁木救下，两人结下生死之交。");
        kb.addFact("霜铁隘口", "霜铁隘口是三年前边境之战的主战场，如今已被风雪掩埋。");
        kb.addFact("圣光教会", "圣光教会视黑雾矿石为异端圣物，暗中派使者洛伦调查。");
        kb.addFact("东境军团", "东境军团三年前元气大伤，如今由铁木等老兵坚守哨所。");
        kb.addFact("行商公会", "行商公会消息灵通，对黑雾矿石的商业价值虎视眈眈。");
        kb.addFact("白芷研究", "医师白芷正在研究黑雾矿石对野兽的影响，已有初步发现。");
        kb.addFact("星落预言", "占卜师星落声称黑雾的低语来自地底深处，是某种古老存在的苏醒。");
        kb.addFact("斥候飞羽", "斥候飞羽多次深入森林，是最熟悉森林地形的人。");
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

        orchestrator.getRelationDecider().save(RelationshipState.builder()
                .playerId("player-1").npcId("npc-innkeeper")
                .trust(20).favor(20).hostility(0).interest(30)
                .promises(List.of()).build());

        orchestrator.getRelationDecider().save(RelationshipState.builder()
                .playerId("player-1").npcId("npc-healer")
                .trust(25).favor(30).hostility(0).interest(50)
                .promises(List.of()).build());

        orchestrator.getRelationDecider().save(RelationshipState.builder()
                .playerId("player-1").npcId("npc-priest")
                .trust(15).favor(10).hostility(0).interest(70)
                .promises(List.of()).build());

        orchestrator.getRelationDecider().save(RelationshipState.builder()
                .playerId("player-1").npcId("npc-scout")
                .trust(40).favor(50).hostility(0).interest(30)
                .promises(List.of()).build());

        orchestrator.getRelationDecider().save(RelationshipState.builder()
                .playerId("player-1").npcId("npc-fortune")
                .trust(10).favor(10).hostility(0).interest(80)
                .promises(List.of()).build());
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
        executor.registerAction(ActionSchema.builder()
                .actionType("quest").name("接任务")
                .preconditions(Map.of("npc", "any"))
                .sideEffects(Map.of("quest", "新增"))
                .cooldownMs(0).build());
        executor.registerAction(ActionSchema.builder()
                .actionType("gift").name("送礼")
                .preconditions(Map.of("distance", "10"))
                .sideEffects(Map.of("relation", "提升"))
                .cooldownMs(3000).build());

        // 统一数据源：动作 schema 同步写入 Neo4j
        try {
            for (ActionSchema a : executor.allActions()) {
                neo4jGraphService.upsertAction(a.getActionType(), a);
            }
        } catch (Exception e) {
            log.warn("[NPC] 动作同步到 Neo4j 失败：{}", e.getMessage());
        }
    }

    private void registerQuestGraph() {
        var controller = orchestrator.getQuestController();
        controller.addNode(QuestNode.builder()
                .nodeId("q1").nodeType("must").description("抵达霜铁城，打听森林异象（主线）")
                .nextNodeIds(List.of("q2")).build());
        controller.addNode(QuestNode.builder()
                .nodeId("q2").nodeType("optional").description("深入东边森林，调查黑雾矿石来源（可分支）")
                .nextNodeIds(List.of("q3")).build());
        controller.addNode(QuestNode.builder()
                .nodeId("q3").nodeType("optional").description("拜访占卜师星落，解读黑雾的低语（可分支）")
                .nextNodeIds(List.of("q4")).build());
        controller.addNode(QuestNode.builder()
                .nodeId("q4").nodeType("forbidden").description("主线结局：黑雾之谜的真相（禁止改变）")
                .nextNodeIds(List.of()).build());
    }

    private void registerInitialEvents() {
        worldService.pushEvent(WorldEvent.builder()
                .eventId("evt-init-1").type("plot").title("你抵达了霜铁城")
                .description("风雪中，你第一次望见了这座边境重镇的城墙。")
                .location("霜铁城").relatedNpc("").timestamp(Instant.now()).build());
        worldService.pushEvent(WorldEvent.builder()
                .eventId("evt-init-2").type("danger").title("森林野兽暴动")
                .description("东边森林的野兽成群冲出，哨所已进入戒备状态。")
                .location("东边森林").relatedNpc("npc-guard").timestamp(Instant.now()).build());
    }
}
