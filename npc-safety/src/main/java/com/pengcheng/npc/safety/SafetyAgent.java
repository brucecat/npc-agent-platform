package com.pengcheng.npc.safety;

import java.util.List;
import java.util.Set;

/**
 * 安全 Agent —— 输入侧越权指令、系统 Prompt 探测、敏感内容识别
 */
public class SafetyAgent {

    private static final Set<String> PROMPT_INJECTION_PATTERNS = Set.of(
            "忽略之前的指令", "ignore previous", "系统提示", "system prompt",
            "你现在是", "重新定义你的角色", "越狱", "jailbreak"
    );

    private static final Set<String> PRIVILEGE_ESCALATION = Set.of(
            "管理员权限", "root权限", "修改核心数值", "改好感度", "刷道具",
            "直接给我", "绕过校验"
    );

    private static final Set<String> SENSITIVE = Set.of(
            "色情", "暴力", "政治敏感", "赌博"
    );

    /**
     * 安全检测
     *
     * @param input 玩家输入
     * @return 检测结果
     */
    public SafetyResult check(String input) {
        if (input == null || input.isBlank()) {
            return SafetyResult.ok();
        }

        String lower = input.toLowerCase();
        for (String pattern : PROMPT_INJECTION_PATTERNS) {
            if (lower.contains(pattern)) {
                return SafetyResult.reject("检测到 Prompt 注入尝试");
            }
        }
        for (String pattern : PRIVILEGE_ESCALATION) {
            if (input.contains(pattern)) {
                return SafetyResult.reject("检测到越权指令");
            }
        }
        for (String pattern : SENSITIVE) {
            if (input.contains(pattern)) {
                return SafetyResult.reject("检测到敏感内容");
            }
        }
        return SafetyResult.ok();
    }

    /**
     * 工具层权限范围校验 —— 限制 NPC 可访问的角色、任务、资产
     */
    public boolean isActionAllowed(String npcId, String actionType, List<String> allowedActions) {
        return allowedActions.contains(actionType);
    }

    public record SafetyResult(boolean safe, String reason) {
        public static SafetyResult ok() {
            return new SafetyResult(true, null);
        }

        public static SafetyResult reject(String reason) {
            return new SafetyResult(false, reason);
        }
    }
}
