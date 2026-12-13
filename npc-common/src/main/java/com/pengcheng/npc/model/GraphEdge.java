package com.pengcheng.npc.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * 图关系 —— Neo4j 中的一条边（KNOWS/FRIEND_OF/CRUSH_ON/OWES 等）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GraphEdge {

    /** 源节点 ID */
    private String source;

    /** 目标节点 ID */
    private String target;

    /** 关系类型 */
    private String type;

    /** 附加属性（如 favor、amount） */
    private Map<String, Object> properties;
}
