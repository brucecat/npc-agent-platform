package com.pengcheng.npc.bootstrap.controller;

import com.pengcheng.npc.agent.NpcAgentOrchestrator;
import com.pengcheng.npc.bootstrap.service.WorldService;
import com.pengcheng.npc.model.DialogueResult;
import com.pengcheng.npc.model.Entity;
import com.pengcheng.npc.model.Faction;
import com.pengcheng.npc.model.Location;
import com.pengcheng.npc.model.Memory;
import com.pengcheng.npc.model.Persona;
import com.pengcheng.npc.model.RelationshipState;
import com.pengcheng.npc.model.WorldEvent;
import com.pengcheng.npc.model.WorldStory;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * NPC Agent REST API
 */
@RestController
@RequestMapping("/api/v1")
public class NpcController {

    private final NpcAgentOrchestrator orchestrator;
    private final WorldService worldService;

    public NpcController(NpcAgentOrchestrator orchestrator, WorldService worldService) {
        this.orchestrator = orchestrator;
        this.worldService = worldService;
    }

    /** 与 NPC 对话（SSE 流式，模拟流式 TTS 低延迟） */
    @PostMapping(value = "/npc/{npcId}/chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter chat(@PathVariable String npcId, @RequestBody Map<String, Object> body) {
        String playerId = (String) body.getOrDefault("playerId", "player-1");
        String input = (String) body.get("input");
        List<Entity> entities = demoWorldEntities();
        double[] npcPos = {10, 0, 10};

        SseEmitter emitter = new SseEmitter(60000L);
        new Thread(() -> {
            try {
                DialogueResult result = orchestrator.chat(npcId, playerId, input, entities, npcPos);

                // 模拟流式输出：逐段发送回复（流式 ASR + 流式 TTS 的简化）
                String reply = result.getReply();
                for (int i = 0; i < reply.length(); i += 3) {
                    String chunk = reply.substring(i, Math.min(i + 3, reply.length()));
                    emitter.send(SseEmitter.event().name("chunk").data(chunk));
                    Thread.sleep(50);
                }
                emitter.send(SseEmitter.event().name("done").data(result));
                emitter.complete();
            } catch (IOException e) {
                emitter.completeWithError(e);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                emitter.complete();
            }
        }).start();
        return emitter;
    }

    /** 查看 NPC 人设 */
    @GetMapping("/npc/{npcId}/persona")
    public Persona persona(@PathVariable String npcId) {
        return orchestrator.getPersonaRepository().get(npcId);
    }

    /** 查看关系状态 */
    @GetMapping("/npc/{npcId}/relation/{playerId}")
    public RelationshipState relation(@PathVariable String npcId, @PathVariable String playerId) {
        return orchestrator.getRelationDecider().get(playerId, npcId);
    }

    /** 查看记忆 */
    @GetMapping("/npc/{npcId}/memory/{playerId}")
    public List<Memory> memory(@PathVariable String npcId, @PathVariable String playerId) {
        return orchestrator.getMemoryManager().retrieve(playerId, npcId, 20);
    }

    /** 查看可执行动作 */
    @GetMapping("/npc/actions")
    public List<?> actions() {
        return orchestrator.getActionExecutor().allActions();
    }

    /** 查看全部 NPC 列表 */
    @GetMapping("/npc/list")
    public List<Persona> npcList() {
        return orchestrator.getPersonaRepository().all();
    }

    /** 世界背景故事 */
    @GetMapping("/world/story")
    public WorldStory worldStory() {
        return worldService.getStory();
    }

    /** 世界地图（地点） */
    @GetMapping("/world/locations")
    public List<Location> locations() {
        return worldService.getLocations();
    }

    /** 势力列表 */
    @GetMapping("/world/factions")
    public List<Faction> factions() {
        return worldService.getFactions();
    }

    /** 世界事件流 */
    @GetMapping("/world/events")
    public List<WorldEvent> events() {
        return worldService.getEvents();
    }

    /** 手动触发一个世界事件 */
    @PostMapping("/world/event/spawn")
    public WorldEvent spawnEvent() {
        return worldService.spawnRandomEvent();
    }

    /** 注入世界事件 */
    @PostMapping("/world/event")
    public Map<String, Object> worldEvent(@RequestBody Map<String, Object> body) {
        String event = (String) body.get("event");
        return Map.of("success", true, "event", event);
    }

    private List<Entity> demoWorldEntities() {
        return List.of(
                Entity.builder().entityId("player-1").type("player").x(12).y(0).z(12).faction("neutral").hp(100).name("旅行者").build(),
                Entity.builder().entityId("item-1").type("item").x(15).y(0).z(10).faction("none").hp(0).name("草药").build(),
                Entity.builder().entityId("npc-2").type("npc").x(20).y(0).z(20).faction("neutral").hp(100).name("守卫队长").build(),
                Entity.builder().entityId("location-1").type("location").x(50).y(0).z(50).faction("none").hp(0).name("东边森林").build()
        );
    }
}
