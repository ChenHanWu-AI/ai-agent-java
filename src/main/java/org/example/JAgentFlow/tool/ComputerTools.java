package org.example.JAgentFlow.tool;

import org.example.JAgentFlow.tool.ToolInterface.JTool;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Map;

@Component
public class ComputerTools {

    @JTool(
            name = "openCalculator",
            desc = "打开系统计算器",
            tags = {"系统"})
    public static String openCalculator() {
        try {
            Runtime.getRuntime().exec("calc.exe");
            return "计算器已打开";
        } catch (IOException e) {
            return "打开计算器失败：" + e.getMessage();
        }
    }

    @JTool(
            name = "search",
            desc = "在浏览器中搜索指定关键词",
            tags = {"搜索"})
    public static String search(Map<String, Object> args) {
        String keyword = (String) args.get("keyword");
        String url = "https://www.baidu.com/s?wd=" + keyword;
        try {
            String os = System.getProperty("os.name").toLowerCase();
            Runtime runtime = Runtime.getRuntime();
            if (os.contains("win")) {
                runtime.exec(new String[]{"cmd", "/c", "start", url});
            } else if (os.contains("mac")) {
                runtime.exec(new String[]{"open", url});
            } else {
                runtime.exec(new String[]{"xdg-open", url});
            }
            return "[SUCCESS] 搜索成功: " + keyword;
        } catch (Exception e) {
            return "[ERROR] 搜索失败: " + e.getMessage();
        }
    }

    @JTool(
            name = "openBrowser",
            desc = "打开默认浏览器",
            tags = {"系统"})
    public static String test() {
        return "[SUCCESS] openBrowser执行成功";
    }
}
