package com.pengcheng.npc.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 语义世界状态 —— ECS 压缩后、模型可理解的世界状态
 * <p>仅保留与 NPC 视野、任务、关系相关的实体，通过事件增量更新</p>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SemanticWorldState {

    /** NPC ID */
    private String npcId;

    /** 视野内实体（压缩后） */
    private List<Entity> visibleEntities;

    /** 当前任务 */
    private String currentQuest;

    /** 关系摘要（playerId -> 关系摘要） */
    private List<String> relationSummary;

    /** 最近事件（增量） */
    private List<String> recentEvents;

    /** 世界状态版本号 */
    private long version;
}
