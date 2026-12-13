package com.pengcheng.npc.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * 记忆单元 —— 事实/事件/偏好/承诺，按重要度、情绪强度、时间衰减管理
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Memory {

    /** 记忆 ID */
    private String memoryId;

    /** 玩家 ID（双重隔离） */
    private String playerId;

    /** NPC ID（双重隔离） */
    private String npcId;

    /** 类型（fact/event/preference/promise） */
    private String type;

    /** 内容 */
    private String content;

    /** 重要度（0-100） */
    private int importance;

    /** 情绪强度（0-100） */
    private int emotionIntensity;

    /** 时间戳 */
    private Instant timestamp;

    /** 来源 */
    private String source;
}
