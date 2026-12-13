package com.pengcheng.npc.bootstrap.config;

import com.pengcheng.npc.bootstrap.service.Neo4jGraphService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 村庄数据初始化器 —— 将「卡卡利科村」的塞尔达式村庄写入 Neo4j
 * <p>林克进入村庄，与 9 位村民互动。村民之间有复杂的关系网</p>
 */
@Component
@Order(1)
public class VillageDataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(VillageDataInitializer.class);

    private final Neo4jGraphService graph;

    public VillageDataInitializer(Neo4jGraphService graph) {
        this.graph = graph;
    }

    @Override
    public void run(String... args) {
        try {
            graph.clearAll();
            registerPlayer();
            registerNpcs();
            registerLocations();
            registerNpcRelations();
            registerItems();
            registerQuests();
            registerPlayerKnowledge();
            log.info("[Village] 卡卡利科村数据已写入 Neo4j");
        } catch (Exception e) {
            log.warn("[Village] Neo4j 初始化失败（图功能降级）：{}", e.getMessage());
        }
    }

    private void registerPlayer() {
        graph.createNode("link", "Player", Map.of(
                "name", "林克",
                "title", "来自海拉鲁的旅人",
                "description", "沉默寡言的剑士，为寻找失踪的伙伴而来"
        ));
    }

    private void registerNpcs() {
        // 9 位村民，各有鲜明人设
        npc("npc-elder", "村长·帕雅", "卡卡利科村的村长，德高望重，知道村里的所有秘密",
                "庄重、和蔼、话里有话", "长辈");
        npc("npc-blacksmith", "铁匠·戈洛", "村里的铁匠，手艺精湛但脾气火爆，欠酒馆老板的钱",
                "粗犷、直率、急性子", "手艺人");
        npc("npc-innkeeper", "酒馆老板·塔萝", "酒馆老板娘，精明泼辣，掌握全村的情报",
                "爽利、八卦、爱打听", "生意人");
        npc("npc-hunter", "猎人·塞洛", "常年在外的猎人，沉默内敛，曾与铁匠是好友",
                "寡言、沉稳、可靠", "游侠");
        npc("npc-herbalist", "药师·米拉", "温柔的药草师，暗恋着猎人塞洛，却不敢表露",
                "温柔、羞涩、细心", "医者");
        npc("npc-bard", "吟游诗人·卡西", "流浪的吟游诗人，爱讲故事，消息灵通",
                "风趣、夸张、爱卖关子", "艺术家");
        npc("npc-farmer", "农夫·多玛", "老实巴交的农夫，最近农田被野猪糟蹋，愁眉不展",
                "憨厚、朴实、絮叨", "农民");
        npc("npc-child", "小孩·柯柯", "村长的孙女，天真烂漫，喜欢缠着人讲故事",
                "童真、好奇、话多", "孩子");
        npc("npc-merchant", "行商·贾三", "路过村庄的行商，与酒馆老板塔萝有生意往来",
                "圆滑、热情、精于算计", "商人");
    }

    private void npc(String id, String name, String desc, String style, String role) {
        graph.createNode(id, "NPC", Map.of(
                "name", name,
                "description", desc,
                "style", style,
                "role", role
        ));
    }

    private void registerLocations() {
        graph.createNode("loc-plaza", "Location", Map.of("name", "村中广场", "description", "村民聚集的中心"));
        graph.createNode("loc-inn", "Location", Map.of("name", "卡卡利科酒馆", "description", "情报与流言的集散地"));
        graph.createNode("loc-smithy", "Location", Map.of("name", "铁匠铺", "description", "叮叮当当的打铁声"));
        graph.createNode("loc-farm", "Location", Map.of("name", "农田", "description", "多玛的庄稼地"));
        graph.createNode("loc-herbal", "Location", Map.of("name", "药草园", "description", "米拉的小药圃"));
    }

    private void registerNpcRelations() {
        // 村民之间的关系网（塞尔达式村庄的灵魂）
        graph.createEdge("npc-elder", "npc-child", "FAMILY_OF", Map.of("note", "祖孙"));
        graph.createEdge("npc-blacksmith", "npc-innkeeper", "OWES", Map.of("amount", 50, "note", "欠酒钱"));
        graph.createEdge("npc-innkeeper", "npc-blacksmith", "RIVALS", Map.of("note", "讨债不成"));
        graph.createEdge("npc-hunter", "npc-blacksmith", "FRIEND_OF", Map.of("note", "旧友"));
        graph.createEdge("npc-herbalist", "npc-hunter", "CRUSH_ON", Map.of("note", "暗恋"));
        graph.createEdge("npc-bard", "npc-innkeeper", "FRIEND_OF", Map.of("note", "常客"));
        graph.createEdge("npc-merchant", "npc-innkeeper", "BUSINESS_WITH", Map.of("note", "供货"));
        graph.createEdge("npc-farmer", "npc-elder", "TRUSTS", Map.of("note", "敬重村长"));
        graph.createEdge("npc-child", "npc-bard", "ADMIRES", Map.of("note", "爱听他讲故事"));
        graph.createEdge("npc-blacksmith", "npc-hunter", "OWES", Map.of("amount", 10, "note", "帮忙修弓"));

        // NPC 所在位置
        graph.createEdge("npc-elder", "loc-plaza", "AT", Map.of());
        graph.createEdge("npc-blacksmith", "loc-smithy", "AT", Map.of());
        graph.createEdge("npc-innkeeper", "loc-inn", "AT", Map.of());
        graph.createEdge("npc-bard", "loc-inn", "AT", Map.of());
        graph.createEdge("npc-farmer", "loc-farm", "AT", Map.of());
        graph.createEdge("npc-herbalist", "loc-herbal", "AT", Map.of());
        graph.createEdge("npc-child", "loc-plaza", "AT", Map.of());
        graph.createEdge("npc-merchant", "loc-plaza", "AT", Map.of());
        graph.createEdge("npc-hunter", "loc-inn", "AT", Map.of());
    }

    private void registerItems() {
        graph.createNode("item-sword", "Item", Map.of("name", "破损的盾牌", "description", "一面老旧但坚固的盾牌，刻着海利亚徽记"));
        graph.createNode("item-herb", "Item", Map.of("name", "治愈草药", "description", "米拉亲手采的草药，能恢复体力"));
        graph.createNode("item-ore", "Item", Map.of("name", "黑雾矿石碎片", "description", "散着黑雾的矿石，来历不明"));
        graph.createNode("item-map", "Item", Map.of("name", "森林地图", "description", "猎人塞洛画的森林地图，标着一条密道"));

        // 谁持有道具
        graph.createEdge("npc-blacksmith", "item-sword", "HAS", Map.of());
        graph.createEdge("npc-herbalist", "item-herb", "HAS", Map.of());
        graph.createEdge("npc-hunter", "item-map", "HAS", Map.of());
        graph.createEdge("npc-merchant", "item-ore", "HAS", Map.of());
    }

    private void registerQuests() {
        graph.createNode("quest-1", "Quest", Map.of("name", "村长的请求", "description", "调查农田被野猪糟蹋的真相"));
        graph.createNode("quest-2", "Quest", Map.of("name", "野猪的巢穴", "description", "猎人塞洛知道野猪出没的地方"));
        graph.createNode("quest-3", "Quest", Map.of("name", "黑雾矿石之谜", "description", "野猪暴动的背后，与黑雾矿石有关"));

        // 线索指向任务
        graph.createEdge("item-map", "quest-2", "CLUE_TO", Map.of());
        graph.createEdge("item-ore", "quest-3", "CLUE_TO", Map.of());

        // 任务链
        graph.createEdge("quest-1", "quest-2", "NEXT", Map.of());
        graph.createEdge("quest-2", "quest-3", "NEXT", Map.of());
    }

    private void registerPlayerKnowledge() {
        // 林克初始认识的人（好感度低，需要互动提升）
        graph.createEdge("link", "npc-elder", "KNOWS", Map.of("favor", 30));
        graph.createEdge("link", "npc-innkeeper", "KNOWS", Map.of("favor", 20));
        graph.createEdge("link", "npc-child", "KNOWS", Map.of("favor", 40));
    }
}
