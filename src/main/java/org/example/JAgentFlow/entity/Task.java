package org.example.JAgentFlow.entity;

import java.util.Map;

/**
 * 表示一个待执行的任务，由AI解析用户指令后生成。
 */
import java.util.List;
import java.util.Map;

public class Task {

    // ✅ 任务唯一ID（DAG核心）
    private String id;

    // ✅ 工具名称
    private String toolName;

    // ✅ 参数
    private Map<String, Object> args;

    // ✅ 依赖任务（可以为空）
    private List<String> dependsOn;

    // 必须要有无参构造（Jackson反序列化需要）
    public Task() {}

    // ================= getter / setter =================

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getToolName() {
        return toolName;
    }

    public void setToolName(String toolName) {
        this.toolName = toolName;
    }

    public Map<String, Object> getArgs() {
        return args;
    }

    public void setArgs(Map<String, Object> args) {
        this.args = args;
    }

    public List<String> getDependsOn() {
        return dependsOn;
    }

    public void setDependsOn(List<String> dependsOn) {
        this.dependsOn = dependsOn;
    }
}