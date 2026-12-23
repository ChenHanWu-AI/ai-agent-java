package org.example.JAgentFlow.Controller;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.JAgentFlow.entity.Task;
import org.example.JAgentFlow.service.TaskParser;
import org.example.JAgentFlow.service.ToolExecutor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

@Component
public class WebSocketHandler extends TextWebSocketHandler {

    @Autowired
    private TaskParser taskParser;
    @Autowired
    private ToolExecutor toolExecutor;
    @Autowired
    private ObjectMapper objectMapper;

    // 线程安全的发送方法
    private void sendMessage(WebSocketSession session, String message) throws IOException {
        synchronized (session) {
            session.sendMessage(new TextMessage(message));
        }
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {

        System.out.println("========== 收到WebSocket消息 ========== " + message.getPayload());
        String userInput = message.getPayload();

        sendMessage(session, "📨 已收到指令，正在分析...");

        // 1️⃣ AI解析
        String tasksJson = taskParser.parseTasks(userInput);

        List<Task> tasks = objectMapper.readValue(tasksJson, new TypeReference<List<Task>>() {});

        if (tasks.isEmpty()) {
            sendMessage(session, "🤖 无法理解您的指令，请尝试其他说法。");
            return;
        }

        // 将浏览器传来的 Raj-main cookie 注入到每个 Task 的 args 中
        String rajcookie = (String) session.getAttributes().get("rajcookie");
        String baseUrl = (String) session.getAttributes().get("_baseUrl");
        for (Task task : tasks) {
            Map<String, Object> args = task.getArgs();
            if (args == null) {
                args = new HashMap<>();
                task.setArgs(args);
            }
            args.putIfAbsent("_rajcookie", rajcookie);
            args.putIfAbsent("_baseUrl", baseUrl);
        }

        String toolNames = tasks.stream()
                .map(Task::getToolName)
                .collect(Collectors.joining("、"));
        sendMessage(session, "🔍 AI分析需要执行：" + toolNames);

        // 2️⃣ DAG执行（核心）
        Map<String, CompletableFuture<String>> futureMap = new HashMap<>();

        for (Task task : tasks) {
            CompletableFuture<String> future;
            //如无依赖
            if (task.getDependsOn() == null || task.getDependsOn().isEmpty()) {
                future = CompletableFuture.supplyAsync(() -> {
                    try {
                        sendMessage(session, "▶️ 开始执行：" + task.getToolName());
                        String result = toolExecutor.execute(task);
                        sendMessage(session, "✅ 完成：" + task.getToolName() + " → " + result);
                        return result;
                    } catch (Exception e) {
                        try {
                            sendMessage(session, "❌ 执行失败：" + task.getToolName() + " → " + e.getMessage());
                        } catch (IOException ignored) {}
                        return "错误";
                    }
                });
            } else {
                String depId = task.getDependsOn().get(0);
                CompletableFuture<String> depFuture = futureMap.get(depId);
                future = depFuture.thenApplyAsync(res -> {
                    try {
                        sendMessage(session, "▶️ 开始执行：" + task.getToolName());
                        String result = toolExecutor.execute(task);
                        sendMessage(session, "✅ 完成：" + task.getToolName() + " → " + result);
                        return result;
                    } catch (Exception e) {
                        try {
                            sendMessage(session, "❌ 执行失败：" + task.getToolName() + " → " + e.getMessage());
                        } catch (IOException ignored) {}
                        return "错误";
                    }
                });
            }

            futureMap.put(task.getId(), future);
        }

        // 3️⃣ 等所有任务完成
        CompletableFuture.allOf(futureMap.values().toArray(new CompletableFuture[0]))
                .thenAccept(v -> {
                    try {
                        sendMessage(session, "🎉 所有任务执行完毕！");
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                });
    }
}