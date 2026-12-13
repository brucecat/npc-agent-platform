package com.pengcheng.npc.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * ECS 实体 —— 游戏世界中的基本单元（玩家/NPC/道具/地点）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Entity {

    /** 实体 ID */
    private String entityId;

    /** 类型（player/npc/item/location） */
    private String type;

    /** 位置（x,y,z） */
    private double x;
    private double y;
    private double z;

    /** 阵营 */
    private String faction;

    /** 血量 */
    private int hp;

    /** 名称 */
    private String name;
}
