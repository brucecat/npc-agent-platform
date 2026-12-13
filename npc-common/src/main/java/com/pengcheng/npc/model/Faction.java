package com.pengcheng.npc.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 势力 —— 霜铁城中的各方势力
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Faction {

    /** 势力 ID */
    private String factionId;

    /** 名称 */
    private String name;

    /** 口号/理念 */
    private String motto;

    /** 描述 */
    private String description;

    /** 势力领袖 NPC ID */
    private String leaderNpcId;

    /** 敌对势力 */
    private List<String> rivals;
}
