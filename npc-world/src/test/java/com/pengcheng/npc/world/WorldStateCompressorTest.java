package com.pengcheng.npc.world;

import com.pengcheng.npc.model.Entity;
import com.pengcheng.npc.model.SemanticWorldState;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 世界状态压缩测试
 */
class WorldStateCompressorTest {

    @Test
    void testCompressOnlyVisibleEntities() {
        WorldStateCompressor compressor = new WorldStateCompressor();

        List<Entity> entities = List.of(
                Entity.builder().entityId("near").type("player").x(10).y(0).z(10).name("近处玩家").build(),
                Entity.builder().entityId("far").type("npc").x(500).y(0).z(500).name("远处NPC").build()
        );

        double[] npcPos = {0, 0, 0};
        SemanticWorldState state = compressor.compress("npc-1", npcPos, entities,
                "主线任务", List.of(), List.of());

        // 只应包含视野内（<50）的实体
        assertEquals(1, state.getVisibleEntities().size());
        assertEquals("near", state.getVisibleEntities().get(0).getEntityId());
    }

    @Test
    void testApplyEventIncrementalUpdate() {
        WorldStateCompressor compressor = new WorldStateCompressor();
        SemanticWorldState state = SemanticWorldState.builder()
                .npcId("npc-1").recentEvents(new java.util.ArrayList<>()).build();

        state = compressor.applyEvent(state, "玩家进入视野");
        assertEquals(1, state.getRecentEvents().size());
        assertTrue(state.getRecentEvents().contains("玩家进入视野"));
    }
}
