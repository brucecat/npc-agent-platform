package com.pengcheng.npc.bootstrap.controller;

import com.pengcheng.npc.agent.NpcAgentOrchestrator;
import com.pengcheng.npc.bootstrap.service.Neo4jGraphService;
import com.pengcheng.npc.model.ActionSchema;
import com.pengcheng.npc.model.Memory;
import com.pengcheng.npc.model.Persona;
import com.pengcheng.npc.model.RelationshipState;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * NPC 管理台 API —— NPC 人设 / 动作 / 记忆 / 关系的集中管理（以 Neo4j 为唯一数据源）
 */
@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {

    private final NpcAgentOrchestrator orchestrator;
    private final Neo4jGraphService graph;

    public AdminController(NpcAgentOrchestrator orchestrator, Neo4jGraphService graph) {
        this.orchestrator = orchestrator;
        this.graph = graph;
    }

    // ============ NPC 人设管理 ============

    /** 全部 NPC 人设（含村庄村民 + 霜铁城角色） */
    @GetMapping("/npc")
    public List<Persona> npcList() {
        return graph.findAllPersonas();
    }

    /** 单个 NPC 人设 */
    @GetMapping("/npc/{npcId}")
    public Persona npcDetail(@PathVariable String npcId) {
        Persona p = graph.findPersona(npcId);
        if (p == null) {
            throw new IllegalArgumentException("NPC 不存在: " + npcId);
        }
        return p;
    }

    /** 创建/更新 NPC 人设 */
    @PostMapping("/npc")
    public Persona saveNpc(@RequestBody Persona persona) {
        if (persona.getNpcId() == null || persona.getNpcId().isBlank()) {
            throw new IllegalArgumentException("npcId 不能为空");
        }
        graph.upsertPersona(persona);
        // 同步到内存缓存，立即生效
        orchestrator.getPersonaRepository().save(persona);
        return persona;
    }

    /** 删除 NPC 人设 */
    @DeleteMapping("/npc/{npcId}")
    public Map<String, Object> deleteNpc(@PathVariable String npcId) {
        graph.deletePersona(npcId);
        return Map.of("success", true, "npcId", npcId);
    }

    // ============ 动作管理 ============

    /** 全部动作 schema */
    @GetMapping("/actions")
    public List<ActionSchema> actions() {
        List<ActionSchema> fromGraph = graph.findAllActions();
        if (!fromGraph.isEmpty()) {
            return fromGraph;
        }
        return orchestrator.getActionExecutor().allActions();
    }

    /** 创建/更新动作 */
    @PostMapping("/action")
    public ActionSchema saveAction(@RequestBody ActionSchema schema) {
        if (schema.getActionType() == null || schema.getActionType().isBlank()) {
            throw new IllegalArgumentException("actionType 不能为空");
        }
        graph.upsertAction(schema.getActionType(), schema);
        orchestrator.getActionExecutor().registerAction(schema);
        return schema;
    }

    // ============ 记忆管理 ============

    /** 某玩家对某 NPC 的全部记忆 */
    @GetMapping("/memory")
    public List<Memory> memories(@RequestParam String playerId, @RequestParam String npcId) {
        List<Memory> fromGraph = graph.findMemories(playerId, npcId);
        if (!fromGraph.isEmpty()) {
            return fromGraph;
        }
        return orchestrator.getMemoryManager().retrieve(playerId, npcId, 100);
    }

    /** 全部记忆（管理台总览） */
    @GetMapping("/memory/all")
    public List<Memory> allMemories() {
        List<Memory> fromGraph = graph.findAllMemories();
        if (!fromGraph.isEmpty()) {
            return fromGraph;
        }
        return orchestrator.getMemoryManager().all();
    }

    /** 手动创建一条记忆 */
    @PostMapping("/memory")
    public Memory createMemory(@RequestBody Map<String, Object> body) {
        String playerId = (String) body.get("playerId");
        String npcId = (String) body.get("npcId");
        String type = (String) body.getOrDefault("type", "fact");
        String content = (String) body.get("content");
        int importance = ((Number) body.getOrDefault("importance", 50)).intValue();
        int emotion = ((Number) body.getOrDefault("emotionIntensity", 30)).intValue();
        String source = (String) body.getOrDefault("source", "admin");

        Memory memory = Memory.builder()
                .memoryId(java.util.UUID.randomUUID().toString())
                .playerId(playerId)
                .npcId(npcId)
                .type(type)
                .content(content)
                .importance(importance)
                .emotionIntensity(emotion)
                .timestamp(Instant.now())
                .source(source)
                .build();
        graph.upsertMemory(memory);
        // 同步内存
        orchestrator.getMemoryManager().remember(playerId, npcId, type, content, importance, emotion);
        return memory;
    }

    /** 删除一条记忆 */
    @DeleteMapping("/memory/{memoryId}")
    public Map<String, Object> deleteMemory(@PathVariable String memoryId) {
        graph.deleteMemory(memoryId);
        orchestrator.getMemoryManager().delete(memoryId);
        return Map.of("success", true, "memoryId", memoryId);
    }

    // ============ 关系管理 ============

    /** 全部关系状态 */
    @GetMapping("/relations")
    public List<RelationshipState> relations() {
        return orchestrator.getRelationDecider().all();
    }

    /** 更新关系状态 */
    @PostMapping("/relation")
    public RelationshipState saveRelation(@RequestBody RelationshipState state) {
        orchestrator.getRelationDecider().save(state);
        return state;
    }

    // ============ 管理台汇总 ============

    /** 管理台总览统计 */
    @GetMapping("/summary")
    public Map<String, Object> summary() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("npcCount", graph.findAllPersonas().size());
        m.put("actionCount", graph.findAllActions().size());
        m.put("memoryCount", graph.findAllMemories().size());
        m.put("relationCount", orchestrator.getRelationDecider().all().size());
        return m;
    }
}
