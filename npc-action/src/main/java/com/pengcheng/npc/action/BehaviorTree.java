package com.pengcheng.npc.action;

import java.util.HashMap;
import java.util.Map;

/**
 * 简化行为树 —— AI 队友双层决策的底层确定性执行
 * <p>LLM 只负责高层目标，行为树负责寻路/攻击/技能释放等实时决策</p>
 */
public class BehaviorTree {

    /**
     * 根据战术目标选择底层行为
     *
     * @param highLevelGoal 高层战术目标（如"绕后"、"保护队友"）
     * @param context       战斗上下文
     * @return 底层行为序列
     */
    public String[] plan(String highLevelGoal, Map<String, Object> context) {
        return switch (highLevelGoal) {
            case "绕后" -> new String[]{"寻路到敌人后方", "释放技能", "攻击"};
            case "保护队友" -> new String[]{"靠近队友", "拦截敌人", "治疗"};
            case "集火" -> new String[]{"锁定目标", "释放技能", "攻击"};
            case "撤退" -> new String[]{"脱离战斗", "寻路到安全区"};
            default -> new String[]{"待命"};
        };
    }

    /**
     * 紧急战斗状态直接进入本地策略，不等待模型响应
     */
    public String emergencyBehavior(int hpPercent) {
        if (hpPercent < 20) {
            return "撤退";
        } else if (hpPercent < 50) {
            return "防御";
        }
        return "进攻";
    }

    /**
     * 构造演示用战斗上下文
     */
    public Map<String, Object> demoContext() {
        Map<String, Object> ctx = new HashMap<>();
        ctx.put("hpPercent", 80);
        ctx.put("enemyCount", 2);
        ctx.put("allyCount", 3);
        return ctx;
    }
}
