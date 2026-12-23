package org.example.JAgentFlow.service;

import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatLanguageModel;
import org.example.JAgentFlow.tool.ToolRegistry;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class TaskParser {

    @Autowired
    private ChatLanguageModel model;

    @Autowired
    private ToolRegistry toolRegistry;

    public String parseTasks(String userMessage) {
        String systemPrompt = toolRegistry.buildSystemPrompt();
        String raw = model.generate(
                SystemMessage.from(systemPrompt),
                UserMessage.from("解析指令：" + userMessage)
        ).content().text();

        // DeepSeek 有时返回 ```json ... ``` 包裹的内容，去掉
        String trimmed = raw.trim();
        if (trimmed.startsWith("```")) {
            int end = trimmed.lastIndexOf("```");
            if (end > 3) {
                trimmed = trimmed.substring(3, end).trim();
                // 去掉开头的 "json" 标记
                if (trimmed.startsWith("json")) {
                    trimmed = trimmed.substring(4).trim();
                }
            }
        }
        return trimmed;
    }
}

