package com.pengcheng.npc.bootstrap.service;

import com.pengcheng.npc.model.ActionSchema;
import com.pengcheng.npc.model.GraphEdge;
import com.pengcheng.npc.model.GraphNode;
import com.pengcheng.npc.model.GraphSnapshot;
import com.pengcheng.npc.model.Memory;
import com.pengcheng.npc.model.Persona;
import org.neo4j.driver.AuthTokens;
import org.neo4j.driver.Driver;
import org.neo4j.driver.GraphDatabase;
import org.neo4j.driver.Record;
import org.neo4j.driver.Result;
import org.neo4j.driver.Session;
import org.neo4j.driver.Transaction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Neo4j 图服务 —— 封装村庄关系图谱的写入与查询
 * <p>连接本地 Neo4j（bolt://localhost:7687），存储「卡卡利科村」的节点与关系</p>
 */
@Service
public class Neo4jGraphService {

    private static final Logger log = LoggerFactory.getLogger(Neo4jGraphService.class);

    private final Driver driver;
    private final String database;

    public Neo4jGraphService(
            @Value("${neo4j.uri:bolt://localhost:7687}") String uri,
            @Value("${neo4j.username:neo4j}") String username,
            @Value("${neo4j.password:123456}") String password,
            @Value("${neo4j.database:neo4j}") String database) {
        this.database = database;
        this.driver = GraphDatabase.driver(uri, AuthTokens.basic(username, password));
    }

    /** 清空图（重新初始化时调用） */
    public void clearAll() {
        try (Session session = driver.session(org.neo4j.driver.SessionConfig.forDatabase(database))) {
            session.executeWrite(tx -> {
                tx.run("MATCH (n) DETACH DELETE n");
                return null;
            });
        }
        log.info("[Neo4j] 已清空图数据");
    }

    /** 创建一个节点 */
    public void createNode(String id, String label, Map<String, Object> props) {
        try (Session session = driver.session(org.neo4j.driver.SessionConfig.forDatabase(database))) {
            session.executeWrite(tx -> {
                StringBuilder sb = new StringBuilder();
                sb.append("MERGE (n:").append(label).append(" {id: $id}) SET n += $props");
                tx.run(sb.toString(), Map.of("id", id, "props", props));
                return null;
            });
        }
    }

    /** 创建一条关系（可带属性） */
    public void createEdge(String sourceId, String targetId, String type, Map<String, Object> props) {
        try (Session session = driver.session(org.neo4j.driver.SessionConfig.forDatabase(database))) {
            session.executeWrite(tx -> {
                String cypher = "MATCH (a {id: $sid}), (b {id: $tid}) " +
                        "MERGE (a)-[r:" + type + "]->(b) SET r += $props";
                tx.run(cypher, Map.of(
                        "sid", sourceId,
                        "tid", targetId,
                        "props", props == null ? Map.of() : props));
                return null;
            });
        }
    }

    /** 查询整张图（所有节点和关系） */
    public GraphSnapshot snapshot() {
        try (Session session = driver.session(org.neo4j.driver.SessionConfig.forDatabase(database))) {
            return session.executeRead(tx -> {
                GraphSnapshot snap = new GraphSnapshot();
                snap.setNodes(new ArrayList<>());
                snap.setEdges(new ArrayList<>());

                // 节点
                Result nodeRes = tx.run("MATCH (n) RETURN n ORDER BY n.id");
                while (nodeRes.hasNext()) {
                    Record r = nodeRes.next();
                    var node = r.get("n").asNode();
                    List<String> labels = new ArrayList<>();
                    node.labels().forEach(labels::add);
                    Map<String, Object> props = new LinkedHashMap<>(node.asMap());
                    String name = (String) props.getOrDefault("name", node.get("id").asString());
                    snap.getNodes().add(GraphNode.builder()
                            .id(node.get("id").asString())
                            .label(labels.isEmpty() ? "Node" : labels.get(0))
                            .name(name)
                            .properties(props)
                            .build());
                }

                // 关系
                Result edgeRes = tx.run("MATCH (a)-[r]->(b) RETURN a.id AS s, b.id AS t, type(r) AS ty, properties(r) AS p");
                while (edgeRes.hasNext()) {
                    Record r = edgeRes.next();
                    snap.getEdges().add(GraphEdge.builder()
                            .source(r.get("s").asString())
                            .target(r.get("t").asString())
                            .type(r.get("ty").asString())
                            .properties(new LinkedHashMap<>(r.get("p").asMap()))
                            .build());
                }
                return snap;
            });
        }
    }

    /** 查询某个 NPC 的关系（林克视角：该 NPC 与玩家、与其他 NPC 的关系） */
    public List<Map<String, Object>> npcRelations(String npcId) {
        try (Session session = driver.session(org.neo4j.driver.SessionConfig.forDatabase(database))) {
            return session.executeRead(tx -> {
                List<Map<String, Object>> result = new ArrayList<>();
                Result res = tx.run(
                        "MATCH (n {id: $id})-[r]-(m) " +
                        "RETURN m.id AS other, m.name AS otherName, labels(m) AS otherLabel, " +
                        "type(r) AS relType, properties(r) AS props " +
                        "ORDER BY relType",
                        Map.of("id", npcId));
                while (res.hasNext()) {
                    Record rec = res.next();
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("otherId", rec.get("other").asString());
                    row.put("otherName", rec.get("otherName").isNull() ? null : rec.get("otherName").asString());
                    row.put("otherLabel", rec.get("otherLabel").asList());
                    row.put("relType", rec.get("relType").asString());
                    row.put("properties", rec.get("props").asMap());
                    result.add(row);
                }
                return result;
            });
        }
    }

    /** 查询两个 NPC 之间的关系（用于打听系统） */
    public List<Map<String, Object>> relationBetween(String npcA, String npcB) {
        try (Session session = driver.session(org.neo4j.driver.SessionConfig.forDatabase(database))) {
            return session.executeRead(tx -> {
                List<Map<String, Object>> result = new ArrayList<>();
                Result res = tx.run(
                        "MATCH (a {id: $a})-[r]-(b {id: $b}) " +
                        "RETURN type(r) AS relType, properties(r) AS props",
                        Map.of("a", npcA, "b", npcB));
                while (res.hasNext()) {
                    Record rec = res.next();
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("relType", rec.get("relType").asString());
                    row.put("properties", rec.get("props").asMap());
                    result.add(row);
                }
                return result;
            });
        }
    }

    /** 更新玩家对 NPC 的好感度 */
    public void updateFavor(String playerId, String npcId, int favorDelta) {
        try (Session session = driver.session(org.neo4j.driver.SessionConfig.forDatabase(database))) {
            session.executeWrite(tx -> {
                tx.run(
                        "MATCH (p {id: $pid})-[r:KNOWS]->(n {id: $nid}) " +
                        "SET r.favor = coalesce(r.favor, 0) + $delta",
                        Map.of("pid", playerId, "nid", npcId, "delta", favorDelta));
                return null;
            });
        }
    }

    // ============ NPC 人设管理（统一数据源） ============

    /** 保存/更新一个 NPC 人设节点 */
    public void upsertPersona(Persona persona) {
        Map<String, Object> props = new LinkedHashMap<>();
        props.put("name", persona.getName());
        props.put("background", persona.getBackground());
        props.put("languageStyle", persona.getLanguageStyle());
        props.put("values", persona.getValues() == null ? List.of() : persona.getValues());
        props.put("taboos", persona.getTaboos() == null ? List.of() : persona.getTaboos());
        props.put("faction", persona.getFaction());
        props.put("timeline", persona.getTimeline() == null ? List.of() : persona.getTimeline());
        props.put("title", persona.getName());
        createNode(persona.getNpcId(), "Persona", props);
        // 同步到 NPC 标签（兼容村庄图谱里的 NPC 节点，保持 name 一致）
        try (Session session = driver.session(org.neo4j.driver.SessionConfig.forDatabase(database))) {
            session.executeWrite(tx -> {
                tx.run("MATCH (n {id: $id}) WHERE n:Persona OR n:NPC SET n.name = $name, n.description = $desc, n.role = $role, n.style = $style",
                        Map.of("id", persona.getNpcId(), "name", persona.getName(),
                                "desc", persona.getBackground(), "role", persona.getFaction(),
                                "style", persona.getLanguageStyle()));
                return null;
            });
        }
    }

    /** 读取单个 NPC 人设（优先 Persona 标签，兼容 NPC 标签节点） */
    public Persona findPersona(String npcId) {
        try (Session session = driver.session(org.neo4j.driver.SessionConfig.forDatabase(database))) {
            return session.executeRead(tx -> {
                Result res = tx.run(
                        "MATCH (n:Persona {id: $id}) RETURN n",
                        Map.of("id", npcId));
                if (!res.hasNext()) {
                    // 兜底：从 NPC 标签节点构造人设（村庄村民）
                    Result npcRes = tx.run(
                            "MATCH (n:NPC {id: $id}) RETURN n",
                            Map.of("id", npcId));
                    if (!npcRes.hasNext()) return null;
                    var node = npcRes.next().get("n").asNode();
                    Map<String, Object> m = node.asMap();
                    return Persona.builder()
                            .npcId(npcId)
                            .name((String) m.getOrDefault("name", npcId))
                            .background((String) m.getOrDefault("description", ""))
                            .languageStyle((String) m.getOrDefault("style", ""))
                            .values(List.of())
                            .taboos(List.of())
                            .faction((String) m.getOrDefault("role", "中立"))
                            .timeline(List.of())
                            .build();
                }
                var node = res.next().get("n").asNode();
                Map<String, Object> m = node.asMap();
                return mapToPersona(npcId, m);
            });
        }
    }

    /** 读取所有 NPC 人设 */
    public List<Persona> findAllPersonas() {
        try (Session session = driver.session(org.neo4j.driver.SessionConfig.forDatabase(database))) {
            return session.executeRead(tx -> {
                List<Persona> result = new ArrayList<>();
                Result res = tx.run("MATCH (n:Persona) RETURN n ORDER BY n.id");
                while (res.hasNext()) {
                    var node = res.next().get("n").asNode();
                    result.add(mapToPersona(node.get("id").asString(), node.asMap()));
                }
                return result;
            });
        }
    }

    private Persona mapToPersona(String npcId, Map<String, Object> m) {
        return Persona.builder()
                .npcId(npcId)
                .name((String) m.getOrDefault("name", npcId))
                .background((String) m.getOrDefault("background", ""))
                .languageStyle((String) m.getOrDefault("languageStyle", ""))
                .values(asStringList(m.get("values")))
                .taboos(asStringList(m.get("taboos")))
                .faction((String) m.getOrDefault("faction", "中立"))
                .timeline(asStringList(m.get("timeline")))
                .build();
    }

    @SuppressWarnings("unchecked")
    private List<String> asStringList(Object o) {
        if (o == null) return List.of();
        if (o instanceof List) {
            List<String> r = new ArrayList<>();
            for (Object item : (List<Object>) o) r.add(String.valueOf(item));
            return r;
        }
        return List.of(String.valueOf(o));
    }

    /** 删除一个 NPC 人设节点及其关系 */
    public void deletePersona(String npcId) {
        try (Session session = driver.session(org.neo4j.driver.SessionConfig.forDatabase(database))) {
            session.executeWrite(tx -> {
                tx.run("MATCH (n {id: $id}) DETACH DELETE n", Map.of("id", npcId));
                return null;
            });
        }
    }

    // ============ NPC 动作管理 ============

    /** 保存/更新一个动作 schema（关联到 NPC 或全局） */
    public void upsertAction(String actionType, ActionSchema schema) {
        Map<String, Object> props = new LinkedHashMap<>();
        props.put("actionType", actionType);
        props.put("name", schema.getName());
        // Neo4j 属性不支持嵌套 Map，序列化为 JSON 字符串存储
        props.put("preconditionsJson", toJson(schema.getPreconditions()));
        props.put("sideEffectsJson", toJson(schema.getSideEffects()));
        props.put("cooldownMs", schema.getCooldownMs());
        createNode("action-" + actionType, "Action", props);
    }

    private String toJson(Object o) {
        try {
            return o == null ? "{}" : new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(o);
        } catch (Exception e) {
            return "{}";
        }
    }

    /** 读取所有动作 schema */
    public List<ActionSchema> findAllActions() {
        try (Session session = driver.session(org.neo4j.driver.SessionConfig.forDatabase(database))) {
            return session.executeRead(tx -> {
                List<ActionSchema> result = new ArrayList<>();
                Result res = tx.run("MATCH (n:Action) RETURN n ORDER BY n.id");
                while (res.hasNext()) {
                    var node = res.next().get("n").asNode();
                    Map<String, Object> m = node.asMap();
                    result.add(ActionSchema.builder()
                            .actionType((String) m.get("actionType"))
                            .name((String) m.get("name"))
                            .preconditions(fromJsonMap((String) m.getOrDefault("preconditionsJson", "{}")))
                            .sideEffects(fromJsonMap((String) m.getOrDefault("sideEffectsJson", "{}")))
                            .cooldownMs(((Number) m.getOrDefault("cooldownMs", 0)).longValue())
                            .build());
                }
                return result;
            });
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, String> fromJsonMap(String json) {
        try {
            Map<String, Object> m = new com.fasterxml.jackson.databind.ObjectMapper().readValue(json, Map.class);
            Map<String, String> r = new LinkedHashMap<>();
            m.forEach((k, v) -> r.put(k, String.valueOf(v)));
            return r;
        } catch (Exception e) {
            return Map.of();
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, String> asStringMap(Object o) {
        if (o == null) return Map.of();
        Map<String, String> r = new LinkedHashMap<>();
        if (o instanceof Map) {
            ((Map<Object, Object>) o).forEach((k, v) -> r.put(String.valueOf(k), String.valueOf(v)));
        }
        return r;
    }

    // ============ NPC 记忆管理（含重要性/衰减配置） ============

    /** 保存一条记忆 */
    public void upsertMemory(Memory memory) {
        Map<String, Object> props = new LinkedHashMap<>();
        props.put("playerId", memory.getPlayerId());
        props.put("npcId", memory.getNpcId());
        props.put("type", memory.getType());
        props.put("content", memory.getContent());
        props.put("importance", memory.getImportance());
        props.put("emotionIntensity", memory.getEmotionIntensity());
        props.put("timestamp", memory.getTimestamp() == null ? Instant.now().toEpochMilli() : memory.getTimestamp().toEpochMilli());
        props.put("source", memory.getSource() == null ? "admin" : memory.getSource());
        createNode(memory.getMemoryId(), "Memory", props);
    }

    /** 读取某玩家对某 NPC 的全部记忆 */
    public List<Memory> findMemories(String playerId, String npcId) {
        try (Session session = driver.session(org.neo4j.driver.SessionConfig.forDatabase(database))) {
            return session.executeRead(tx -> {
                List<Memory> result = new ArrayList<>();
                Result res = tx.run(
                        "MATCH (n:Memory {playerId: $pid, npcId: $nid}) RETURN n ORDER BY n.timestamp DESC",
                        Map.of("pid", playerId, "nid", npcId));
                while (res.hasNext()) {
                    var node = res.next().get("n").asNode();
                    Map<String, Object> m = node.asMap();
                    long ts = ((Number) m.getOrDefault("timestamp", 0L)).longValue();
                    result.add(Memory.builder()
                            .memoryId(node.get("id").asString())
                            .playerId((String) m.get("playerId"))
                            .npcId((String) m.get("npcId"))
                            .type((String) m.get("type"))
                            .content((String) m.get("content"))
                            .importance(((Number) m.getOrDefault("importance", 0)).intValue())
                            .emotionIntensity(((Number) m.getOrDefault("emotionIntensity", 0)).intValue())
                            .timestamp(Instant.ofEpochMilli(ts))
                            .source((String) m.getOrDefault("source", "admin"))
                            .build());
                }
                return result;
            });
        }
    }

    /** 读取全部记忆（管理台用） */
    public List<Memory> findAllMemories() {
        try (Session session = driver.session(org.neo4j.driver.SessionConfig.forDatabase(database))) {
            return session.executeRead(tx -> {
                List<Memory> result = new ArrayList<>();
                Result res = tx.run("MATCH (n:Memory) RETURN n ORDER BY n.timestamp DESC");
                while (res.hasNext()) {
                    var node = res.next().get("n").asNode();
                    Map<String, Object> m = node.asMap();
                    long ts = ((Number) m.getOrDefault("timestamp", 0L)).longValue();
                    result.add(Memory.builder()
                            .memoryId(node.get("id").asString())
                            .playerId((String) m.get("playerId"))
                            .npcId((String) m.get("npcId"))
                            .type((String) m.get("type"))
                            .content((String) m.get("content"))
                            .importance(((Number) m.getOrDefault("importance", 0)).intValue())
                            .emotionIntensity(((Number) m.getOrDefault("emotionIntensity", 0)).intValue())
                            .timestamp(Instant.ofEpochMilli(ts))
                            .source((String) m.getOrDefault("source", "admin"))
                            .build());
                }
                return result;
            });
        }
    }

    /** 删除一条记忆 */
    public void deleteMemory(String memoryId) {
        try (Session session = driver.session(org.neo4j.driver.SessionConfig.forDatabase(database))) {
            session.executeWrite(tx -> {
                tx.run("MATCH (n:Memory {id: $id}) DETACH DELETE n", Map.of("id", memoryId));
                return null;
            });
        }
    }

    public Driver getDriver() {
        return driver;
    }
}
