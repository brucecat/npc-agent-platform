package com.pengcheng.npc.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 剧情图（QuestGraph）—— 定义必须发生、允许变化、禁止改变的节点
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QuestNode {

    /** 节点 ID */
    private String nodeId;

    /** 节点类型（must/optional/forbidden） */
    private String nodeType;

    /** 节点描述 */
    private String description;

    /** 连接的下一节点 */
    private List<String> nextNodeIds;
}
