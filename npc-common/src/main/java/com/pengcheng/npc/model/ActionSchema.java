package com.pengcheng.npc.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * 动作 Schema —— 可执行动作（移动/跟随/拾取/治疗/交易/任务协作）
 * <p>带前置条件与副作用，行动 Agent 先校验再提交</p>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ActionSchema {

    /** 动作类型 */
    private String actionType;

    /** 动作名称 */
    private String name;

    /** 前置条件（如距离 < X、冷却 <= 0、权限） */
    private Map<String, String> preconditions;

    /** 副作用 */
    private Map<String, String> sideEffects;

    /** 冷却时间（毫秒） */
    private long cooldownMs;
}
