package org.example.JAgentFlow.tool.ToolInterface;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface JTool {

    String name();      // 工具名称（必须和调用一致）

    String desc();      // 给AI看的描述（很关键）

    String[] tags() default {}; // 后续做过滤用
}