package com.pengcheng.npc.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 人设 Schema —— 角色背景、语言风格、价值观、禁忌、阵营、时间线
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Persona {

    /** NPC ID */
    private String npcId;

    /** 姓名 */
    private String name;

    /** 角色背景 */
    private String background;

    /** 语言风格 */
    private String languageStyle;

    /** 价值观 */
    private List<String> values;

    /** 禁忌 */
    private List<String> taboos;

    /** 阵营 */
    private String faction;

    /** 时间线（关键事件） */
    private List<String> timeline;
}
