package com.pengcheng.npc.bootstrap.service;

import com.pengcheng.npc.model.GraphEdge;
import com.pengcheng.npc.model.GraphNode;
import com.pengcheng.npc.model.GraphSnapshot;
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

    public Driver getDriver() {
        return driver;
    }
}
