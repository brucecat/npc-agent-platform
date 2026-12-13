package com.pengcheng.npc.memory;

import com.pengcheng.npc.model.Memory;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * 记忆 Agent —— 事实/事件/偏好/承诺分类 + 重要度/情绪/时间衰减 + 双重隔离
 */
public class MemoryManager {

    private final ConcurrentMap<String, Memory> memories = new ConcurrentHashMap<>();

    /**
     * 提取并保存记忆
     *
     * @param playerId 玩家 ID（隔离维度）
     * @param npcId    NPC ID（隔离维度）
     * @param type     类型（fact/event/preference/promise）
     * @param content  内容
     * @param importance 重要度
     * @param emotion   情绪强度
     */
    public Memory remember(String playerId, String npcId, String type, String content,
                           int importance, int emotion) {
        Memory memory = Memory.builder()
                .memoryId(UUID.randomUUID().toString())
                .playerId(playerId)
                .npcId(npcId)
                .type(type)
                .content(content)
                .importance(importance)
                .emotionIntensity(emotion)
                .timestamp(Instant.now())
                .source("interaction")
                .build();
        memories.put(memory.getMemoryId(), memory);
        return memory;
    }

    /**
     * 检索玩家与 NPC 之间的相关记忆（按时间衰减后的权重排序）
     */
    public List<Memory> retrieve(String playerId, String npcId, int limit) {
        Instant now = Instant.now();
        return memories.values().stream()
                .filter(m -> m.getPlayerId().equals(playerId) && m.getNpcId().equals(npcId))
                .sorted(Comparator.comparingDouble((Memory m) -> decayedWeight(m, now)).reversed())
                .limit(limit)
                .toList();
    }

    /**
     * 时间衰减权重：重要度 + 情绪强度，随时间指数衰减
     */
    private double decayedWeight(Memory m, Instant now) {
        long hours = Duration.between(m.getTimestamp(), now).toHours();
        double decay = Math.exp(-hours / 24.0); // 24 小时半衰期
        return (m.getImportance() * 0.7 + m.getEmotionIntensity() * 0.3) * decay;
    }

    /**
     * 语义冲突处理：保留来源与时间版本，不直接覆盖旧记忆
     */
    public List<Memory> conflictingMemories(String playerId, String npcId, String keyword) {
        List<Memory> result = new ArrayList<>();
        for (Memory m : memories.values()) {
            if (m.getPlayerId().equals(playerId) && m.getNpcId().equals(npcId)
                    && m.getContent().contains(keyword)) {
                result.add(m);
            }
        }
        return result;
    }

    public List<Memory> all() {
        return new ArrayList<>(memories.values());
    }

    /**
     * 删除一条记忆（管理台用）
     */
    public Memory delete(String memoryId) {
        return memories.remove(memoryId);
    }

    /**
     * 手动注入一条记忆（管理台用，可指定全部字段）
     */
    public Memory remember(String playerId, String npcId, String type, String content,
                           int importance, int emotion, Instant timestamp, String source) {
        Memory memory = Memory.builder()
                .memoryId(UUID.randomUUID().toString())
                .playerId(playerId)
                .npcId(npcId)
                .type(type)
                .content(content)
                .importance(importance)
                .emotionIntensity(emotion)
                .timestamp(timestamp == null ? Instant.now() : timestamp)
                .source(source == null ? "admin" : source)
                .build();
        memories.put(memory.getMemoryId(), memory);
        return memory;
    }
}
