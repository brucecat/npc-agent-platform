package com.pengcheng.npc.memory;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 记忆管理器测试
 */
class MemoryManagerTest {

    @Test
    void testDoubleIsolation() {
        MemoryManager manager = new MemoryManager();
        manager.remember("player-1", "npc-1", "fact", "玩家1的记忆", 80, 50);
        manager.remember("player-2", "npc-1", "fact", "玩家2的记忆", 80, 50);

        // 玩家1只能检索到自己的记忆
        List<com.pengcheng.npc.model.Memory> p1Memories = manager.retrieve("player-1", "npc-1", 10);
        assertEquals(1, p1Memories.size());
        assertEquals("玩家1的记忆", p1Memories.get(0).getContent());

        // 玩家2只能检索到自己的记忆
        List<com.pengcheng.npc.model.Memory> p2Memories = manager.retrieve("player-2", "npc-1", 10);
        assertEquals(1, p2Memories.size());
        assertEquals("玩家2的记忆", p2Memories.get(0).getContent());
    }

    @Test
    void testHighImportanceRankedFirst() {
        MemoryManager manager = new MemoryManager();
        manager.remember("p1", "n1", "fact", "普通记忆", 30, 20);
        manager.remember("p1", "n1", "promise", "重要承诺", 90, 80);

        var memories = manager.retrieve("p1", "n1", 10);
        // 重要承诺应排在前面
        assertEquals("重要承诺", memories.get(0).getContent());
    }
}
