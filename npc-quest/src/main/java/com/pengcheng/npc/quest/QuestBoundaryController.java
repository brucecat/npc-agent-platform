package com.pengcheng.npc.quest;

import com.pengcheng.npc.model.QuestNode;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 剧情边界控制器 —— 动态剧情只能在开放节点生成支线
 * <p>节点分级：must（必须发生）/ optional（允许变化）/ forbidden（禁止改变）</p>
 */
public class QuestBoundaryController {

    private final Map<String, QuestNode> nodes = new ConcurrentHashMap<>();

    public void addNode(QuestNode node) {
        nodes.put(node.getNodeId(), node);
    }

    /**
     * 判断节点是否允许生成动态支线内容
     */
    public boolean canBranch(String nodeId) {
        QuestNode node = nodes.get(nodeId);
        return node != null && "optional".equals(node.getNodeType());
    }

    /**
     * 判断节点是否禁止改变
     */
    public boolean isForbidden(String nodeId) {
        QuestNode node = nodes.get(nodeId);
        return node != null && "forbidden".equals(node.getNodeType());
    }

    /**
     * 判断节点是否必须发生（主线）
     */
    public boolean isMandatory(String nodeId) {
        QuestNode node = nodes.get(nodeId);
        return node != null && "must".equals(node.getNodeType());
    }

    /**
     * 校验剧情规划是否越界
     */
    public boolean validateBranch(String nodeId, String proposedContent) {
        // 禁止改变的节点不允许任何支线
        if (isForbidden(nodeId)) {
            return false;
        }
        // 必须节点不允许改变主线，但可生成不影响主线的支线
        if (isMandatory(nodeId)) {
            return !proposedContent.contains("改变主线") && !proposedContent.contains("奖励");
        }
        return true;
    }

    public List<QuestNode> allNodes() {
        return nodes.values().stream().toList();
    }
}
