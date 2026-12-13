package com.pengcheng.npc.action;

import com.pengcheng.npc.model.ActionSchema;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 动作执行器 —— 校验前置条件（距离/冷却/权限），再提交动作
 * <p>Action Schema 校验通过后生成 action_id，游戏服务执行后返回真实结果</p>
 */
public class ActionExecutor {

    private final Map<String, ActionSchema> schemas = new ConcurrentHashMap<>();
    private final Map<String, Long> lastExecuteTime = new ConcurrentHashMap<>();

    public void registerAction(ActionSchema schema) {
        schemas.put(schema.getActionType(), schema);
    }

    public List<ActionSchema> allActions() {
        return schemas.values().stream().toList();
    }

    /**
     * 校验动作合法性（前置条件）
     *
     * @param actionType 动作类型
     * @param context    执行上下文（如距离、权限等）
     * @return 校验结果
     */
    public ValidationResult validate(String actionType, Map<String, Object> context) {
        ActionSchema schema = schemas.get(actionType);
        if (schema == null) {
            return ValidationResult.fail("未知动作: " + actionType);
        }

        // 校验前置条件
        for (Map.Entry<String, String> pre : schema.getPreconditions().entrySet()) {
            String condition = pre.getKey();
            String expected = pre.getValue();
            if (!checkCondition(condition, expected, context)) {
                return ValidationResult.fail("前置条件不满足: " + condition + " 需要 " + expected);
            }
        }

        // 校验冷却
        Long last = lastExecuteTime.get(actionType);
        if (last != null && System.currentTimeMillis() - last < schema.getCooldownMs()) {
            return ValidationResult.fail("动作冷却中");
        }

        return ValidationResult.ok();
    }

    /**
     * 执行动作（返回 action_id）
     */
    public String execute(String actionType, Map<String, Object> context) {
        ValidationResult validation = validate(actionType, context);
        if (!validation.isValid()) {
            throw new IllegalStateException(validation.getMessage());
        }
        lastExecuteTime.put(actionType, System.currentTimeMillis());
        return actionType + "-" + System.currentTimeMillis();
    }

    private boolean checkCondition(String condition, String expected, Map<String, Object> context) {
        if (!context.containsKey(condition)) {
            return false;
        }
        Object actual = context.get(condition);
        return switch (condition) {
            case "distance" -> Double.parseDouble(actual.toString()) <= Double.parseDouble(expected);
            case "permission" -> actual.toString().equals(expected);
            default -> true;
        };
    }

    public record ValidationResult(boolean valid, String message) {
        public static ValidationResult ok() {
            return new ValidationResult(true, "OK");
        }

        public static ValidationResult fail(String message) {
            return new ValidationResult(false, message);
        }

        public boolean isValid() {
            return valid;
        }

        public String getMessage() {
            return message;
        }
    }
}
