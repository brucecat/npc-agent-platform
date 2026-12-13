package com.pengcheng.npc.world;

import com.pengcheng.npc.model.Entity;
import com.pengcheng.npc.model.SemanticWorldState;

import java.util.ArrayList;
import java.util.List;

/**
 * 世界状态压缩器 —— 将 ECS 数据转换为 SemanticWorldState
 * <p>仅保留与 NPC 视野、任务、关系相关的实体，通过事件增量更新</p>
 */
public class WorldStateCompressor {

    /** 视野半径 */
    private static final double VIEW_RADIUS = 50.0;

    /**
     * 压缩世界状态：只保留视野内的实体 + 关系/任务相关实体
     *
     * @param npcId       NPC ID
     * @param npcPosition NPC 位置
     * @param allEntities 全部实体（ECS）
     * @param currentQuest 当前任务
     * @param relationSummary 关系摘要
     * @param recentEvents 最近事件
     * @return 语义世界状态
     */
    public SemanticWorldState compress(String npcId,
                                       double[] npcPosition,
                                       List<Entity> allEntities,
                                       String currentQuest,
                                       List<String> relationSummary,
                                       List<String> recentEvents) {
        List<Entity> visible = new ArrayList<>();
        for (Entity e : allEntities) {
            if (e.getEntityId().equals(npcId)) {
                continue;
            }
            // 视野内实体
            if (inView(npcPosition, e)) {
                visible.add(e);
            }
        }
        // 只保留前 N 个（压缩），按距离排序
        visible.sort((a, b) -> Double.compare(
                distance(npcPosition, a), distance(npcPosition, b)));

        return SemanticWorldState.builder()
                .npcId(npcId)
                .visibleEntities(visible.stream().limit(10).toList())
                .currentQuest(currentQuest)
                .relationSummary(relationSummary == null ? List.of() : relationSummary)
                .recentEvents(recentEvents == null ? List.of() : recentEvents)
                .version(System.currentTimeMillis())
                .build();
    }

    /**
     * 事件增量更新：只更新变化的部分，避免全量重建
     */
    public SemanticWorldState applyEvent(SemanticWorldState state, String event) {
        List<String> events = new ArrayList<>(state.getRecentEvents());
        events.add(event);
        // 只保留最近 20 条
        if (events.size() > 20) {
            events = events.subList(events.size() - 20, events.size());
        }
        state.setRecentEvents(events);
        state.setVersion(System.currentTimeMillis());
        return state;
    }

    private boolean inView(double[] npcPos, Entity e) {
        return distance(npcPos, e) <= VIEW_RADIUS;
    }

    private double distance(double[] npcPos, Entity e) {
        double dx = npcPos[0] - e.getX();
        double dy = npcPos[1] - e.getY();
        double dz = npcPos[2] - e.getZ();
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }
}
