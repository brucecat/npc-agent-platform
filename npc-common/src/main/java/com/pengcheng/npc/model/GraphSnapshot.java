package com.pengcheng.npc.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 关系图谱 —— 一次完整图谱查询的结果
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GraphSnapshot {

    /** 所有节点 */
    private List<GraphNode> nodes;

    /** 所有关系边 */
    private List<GraphEdge> edges;
}
