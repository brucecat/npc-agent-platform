package com.pengcheng.npc.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * 图节点 —— Neo4j 中的一个节点（NPC/Player/Location/Item/Quest）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GraphNode {

    /** 节点 ID */
    private String id;

    /** 节点标签（NPC/Player/Location/Item/Quest） */
    private String label;

    /** 名称 */
    private String name;

    /** 附加属性 */
    private Map<String, Object> properties;
}
