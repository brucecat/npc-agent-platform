package com.pengcheng.npc.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 对话上下文 —— 一次 NPC 对话的完整上下文
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DialogueContext {

    /** NPC ID */
    private String npcId;

    /** 玩家 ID */
    private String playerId;

    /** 玩家输入 */
    private String playerInput;

    /** 语义世界状态 */
    private SemanticWorldState worldState;

    /** 人设 */
    private Persona persona;

    /** 关系状态 */
    private RelationshipState relationship;

    /** 相关记忆 */
    private List<Memory> relevantMemories;

    /** 世界观事实（GraphRAG 检索） */
    private List<String> worldFacts;
}
