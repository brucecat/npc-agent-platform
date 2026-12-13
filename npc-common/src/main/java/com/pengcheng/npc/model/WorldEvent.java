package com.pengcheng.npc.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * 世界事件 —— 会呼吸的世界中的动态事件
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorldEvent {

    /** 事件 ID */
    private String eventId;

    /** 事件类型（danger/opportunity/gossip/weather/plot） */
    private String type;

    /** 事件标题 */
    private String title;

    /** 事件描述 */
    private String description;

    /** 发生地点 */
    private String location;

    /** 相关 NPC */
    private String relatedNpc;

    /** 时间戳 */
    private Instant timestamp;
}
