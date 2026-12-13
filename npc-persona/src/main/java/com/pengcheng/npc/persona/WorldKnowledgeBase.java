package com.pengcheng.npc.persona;

import com.pengcheng.npc.model.Persona;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 世界观知识库 —— 存储地区、历史事件、角色关系等事实
 * <p>GraphRAG 简化版：内存存储 + 关键词检索（可替换为 PG + Milvus 向量检索）</p>
 */
public class WorldKnowledgeBase {

    private final Map<String, String> facts = new ConcurrentHashMap<>();

    public void addFact(String key, String fact) {
        facts.put(key, fact);
    }

    /**
     * 检索与查询相关的世界观事实（关键词匹配）
     */
    public List<String> retrieve(String query) {
        return facts.entrySet().stream()
                .filter(e -> containsKeyword(query, e.getKey()) || containsKeyword(query, e.getValue()))
                .map(Map.Entry::getValue)
                .toList();
    }

    public java.util.List<Map.Entry<String, String>> allFacts() {
        return facts.entrySet().stream().toList();
    }

    private boolean containsKeyword(String query, String text) {
        if (query == null || query.isBlank()) {
            return false;
        }
        // 简化：检查是否包含相同的关键字
        for (String word : query.split("[\\s，。！？,.!?]+")) {
            if (word.length() >= 2 && text.contains(word)) {
                return true;
            }
        }
        return false;
    }
}
