package com.pengcheng.npc.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 关系状态 —— 信任、好感、敌意、利益、历史承诺
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RelationshipState {

    /** 玩家 ID */
    private String playerId;

    /** NPC ID */
    private String npcId;

    /** 信任度（0-100） */
    private int trust;

    /** 好感度（0-100） */
    private int favor;

    /** 敌意（0-100） */
    private int hostility;

    /** 利益关联（0-100） */
    private int interest;

    /** 历史承诺 */
    private List<String> promises;
}
