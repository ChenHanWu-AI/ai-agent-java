package org.example.JAgentFlow.service;

import org.example.JAgentFlow.entity.Task;
import org.example.JAgentFlow.tool.RajHttpHelper;
import org.example.JAgentFlow.tool.ToolRegistry;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.util.Map;

@Component
public class ToolExecutor {

    @Autowired
    private ToolRegistry toolRegistry;
    @Autowired
    private RajHttpHelper httpHelper;

    public String execute(Task task) {
        Method method = toolRegistry.getMethod(task.getToolName());
        if (method == null) {
            return "[ERROR] 未知工具：" + task.getToolName();
        }

        try {
            method.setAccessible(true);

            if (method.getParameterCount() > 0) {
                Map<String, Object> args = task.getArgs();
                if (args == null) {
                    args = Map.of();
                }
                // 注入 httpHelper 供工具使用
                args.put("_httpHelper", httpHelper);
                return method.invoke(null, args).toString();
            } else {
                return method.invoke(null).toString();
            }
        } catch (Exception e) {
            e.printStackTrace();
            return "[ERROR] 执行失败：" + task.getToolName() + " → " + e.getMessage();
        }
    }
}
