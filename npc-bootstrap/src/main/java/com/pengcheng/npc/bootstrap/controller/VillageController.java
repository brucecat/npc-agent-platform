package com.pengcheng.npc.bootstrap.controller;

import com.pengcheng.npc.bootstrap.service.Neo4jGraphService;
import com.pengcheng.npc.model.GraphSnapshot;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 村庄 API —— 塞尔达式村庄的关系图谱、打听、探索
 */
@RestController
@RequestMapping("/api/v1/village")
public class VillageController {

    private final Neo4jGraphService graph;

    public VillageController(Neo4jGraphService graph) {
        this.graph = graph;
    }

    /** 整张村庄关系图谱（林克进入村庄看到的全景） */
    @GetMapping("/graph")
    public GraphSnapshot graph() {
        return graph.snapshot();
    }

    /** 某个 NPC 的全部关系 */
    @GetMapping("/npc/{npcId}/relations")
    public List<Map<String, Object>> npcRelations(@PathVariable String npcId) {
        return graph.npcRelations(npcId);
    }

    /** 打听系统：查询 NPC A 对 NPC B 的评价依据（两人之间的关系） */
    @GetMapping("/gossip")
    public Map<String, Object> gossip(
            @RequestParam String from,
            @RequestParam String about) {
        List<Map<String, Object>> relations = graph.relationBetween(from, about);
        return Map.of(
                "from", from,
                "about", about,
                "relations", relations
        );
    }

    /** 互动：提升好感度（送礼/帮忙） */
    @PostMapping("/interact")
    public Map<String, Object> interact(@RequestBody Map<String, Object> body) {
        String playerId = (String) body.getOrDefault("playerId", "link");
        String npcId = (String) body.get("npcId");
        int favorDelta = ((Number) body.getOrDefault("favorDelta", 5)).intValue();
        graph.updateFavor(playerId, npcId, favorDelta);
        return Map.of("success", true, "playerId", playerId, "npcId", npcId);
    }
}
