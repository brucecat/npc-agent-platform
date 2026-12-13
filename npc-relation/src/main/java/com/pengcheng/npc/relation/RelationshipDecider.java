package com.pengcheng.npc.relation;

import com.pengcheng.npc.model.RelationshipState;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 关系决策器 —— 用确定性效用函数计算接受区间
 * <p>NPC 不能对所有玩家请求直接服从，先由效用函数计算接受区间，LLM 仅负责生成自然表达</p>
 */
public class RelationshipDecider {

    private final Map<String, RelationshipState> states = new ConcurrentHashMap<>();

    public void save(RelationshipState state) {
        states.put(key(state.getPlayerId(), state.getNpcId()), state);
    }

    public RelationshipState get(String playerId, String npcId) {
        return states.get(key(playerId, npcId));
    }

    /** 返回所有关系状态（管理台用） */
    public java.util.List<RelationshipState> all() {
        return states.values().stream().toList();
    }

    /**
     * 计算接受度（0-1），判断玩家请求是否在 NPC 接受区间内
     *
     * @param state  关系状态
     * @param request 请求类型（gift/trade/recruit/quest）
     * @return 接受度，>= 0.5 表示接受
     */
    public double acceptance(RelationshipState state, String request) {
        if (state == null) {
            return 0.3; // 无历史关系，默认较低接受度
        }
        // 效用函数：信任 + 好感 - 敌意 + 利益，不同请求权重不同
        double utility = switch (request) {
            case "gift" -> 0.3 * state.getTrust() + 0.4 * state.getFavor()
                    - 0.2 * state.getHostility() + 0.1 * state.getInterest();
            case "trade" -> 0.2 * state.getTrust() + 0.2 * state.getFavor()
                    - 0.3 * state.getHostility() + 0.3 * state.getInterest();
            case "recruit" -> 0.4 * state.getTrust() + 0.2 * state.getFavor()
                    - 0.2 * state.getHostility() + 0.2 * state.getInterest();
            case "quest" -> 0.3 * state.getTrust() + 0.3 * state.getFavor()
                    - 0.1 * state.getHostility() + 0.3 * state.getInterest();
            default -> 0.2 * state.getTrust() + 0.2 * state.getFavor() - 0.2 * state.getHostility();
        };
        // 归一化到 0-1
        return Math.max(0.0, Math.min(1.0, utility / 100.0));
    }

    /**
     * 更新关系（对话/交互后）
     */
    public void updateRelation(RelationshipState state, int trustDelta, int favorDelta, int hostilityDelta) {
        state.setTrust(clamp(state.getTrust() + trustDelta));
        state.setFavor(clamp(state.getFavor() + favorDelta));
        state.setHostility(clamp(state.getHostility() + hostilityDelta));
        save(state);
    }

    private int clamp(int v) {
        return Math.max(0, Math.min(100, v));
    }

    private String key(String playerId, String npcId) {
        return playerId + ":" + npcId;
    }
}
