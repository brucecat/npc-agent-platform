package com.pengcheng.npc.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 对话结果 —— Agent 编排输出
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DialogueResult {

    /** NPC 回复文本 */
    private String reply;

    /** 意图类型 */
    private String intent;

    /** 触发的动作（可为空） */
    private ActionSchema action;

    /** 引用的世界观事实 */
    private java.util.List<String> citedFacts;

    /** 是否拒绝（安全/关系拒绝） */
    private boolean refused;

    /** 拒绝原因 */
    private String refuseReason;
}
