package org.example.JAgentFlow.tool;

import org.example.JAgentFlow.tool.ToolInterface.JTool;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.util.*;

@Component
public class ToolRegistry {

    private final Map<String, Method> toolMap = new LinkedHashMap<>();
    private final Map<String, JTool> metadataMap = new LinkedHashMap<>();
    private String cachedPrompt;

    public ToolRegistry() {
        scanTools("org.example.JAgentFlow.tool");
    }

    private void scanTools(String basePackage) {
        // 扫描包下所有 @Component 类
        ClassPathScanningCandidateComponentProvider scanner =
                new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AnnotationTypeFilter(Component.class));

        for (BeanDefinition bd : scanner.findCandidateComponents(basePackage)) {
            try {
                Class<?> clazz = Class.forName(bd.getBeanClassName());
                for (Method method : clazz.getDeclaredMethods()) {
                    JTool tool = method.getAnnotation(JTool.class);
                    if (tool != null) {
                        toolMap.put(tool.name(), method);
                        metadataMap.put(tool.name(), tool);
                    }
                }
            } catch (ClassNotFoundException e) {
                throw new RuntimeException(e);
            }
        }
        System.out.println("工具注册完成：" + toolMap.keySet());
    }

    public Map<String, Method> getToolMap() {
        return toolMap;
    }

    public Method getMethod(String toolName) {
        return toolMap.get(toolName);
    }

    /** 动态生成 AI 系统提示词 */
    public String buildSystemPrompt() {
        if (cachedPrompt != null) return cachedPrompt;

        StringBuilder sb = new StringBuilder();
        sb.append("你是一个指令解析器。你的任务是将用户的指令解析为一系列工具调用，以JSON数组格式返回。\n");
        sb.append("可用工具（只能使用这些，不要自己发明）：\n");

        for (Map.Entry<String, JTool> entry : metadataMap.entrySet()) {
            JTool tool = entry.getValue();
            sb.append("- ").append(tool.name());

            // 构建参数说明
            List<String> paramNames = getParamNames(entry.getKey());
            if (!paramNames.isEmpty()) {
                sb.append("：参数 ");
                sb.append(String.join("、", paramNames));
            } else {
                sb.append("：无参数");
            }
            sb.append(" — ").append(tool.desc()).append("\n");
        }

        sb.append("\n规则：\n");
        sb.append("1. 返回JSON数组，每个任务必须包含：id、toolName、args、dependsOn。\n");
        sb.append("2. id 从 t1 开始递增（t1, t2, t3...）。\n");
        sb.append("3. 如果任务有顺序关系（'先A再B'、'然后'、'接着'），后面的任务 dependsOn 前面的任务。\n");
        sb.append("4. 如果任务可以同时执行（'和'、'同时'），dependsOn 为空数组 []。\n");
        sb.append("5. 如果没有参数，args 必须是 {}。\n");
        sb.append("6. 如果无法匹配任何工具，返回 []。\n");
        sb.append("7. 不要添加任何解释，只返回JSON。\n");
        sb.append("8. 【关键】submitOrder 必须放在最后！只要涉及下单，submitOrder 的 dependsOn 必须包含所有其他任务的 id。\n");
        sb.append("9. 【关键】'点X下单'、'X送到Y'：先 addToShoppingCart（和 addAddress 可并行），submitOrder 最后且 dependsOn 包含前面所有 id。\n");
        sb.append("10. 【关键】submitOrder 不需要传 addressBookId，系统会自动找默认地址。\n");

        cachedPrompt = sb.toString();
        return cachedPrompt;
    }

    /** 从方法的 Map 参数推导参数名（简单启发式，后续可以改成注解声明参数） */
    private List<String> getParamNames(String toolName) {
        // 常用参数映射
        Map<String, List<String>> known = new LinkedHashMap<>();
        known.put("addToShoppingCart", Arrays.asList("name（必填，菜名即可）", "amount", "dishFlavor"));
        known.put("getCart", Collections.emptyList());
        known.put("removeFromCart", Arrays.asList("name（菜名即可）", "dishId", "setmealId"));
        known.put("clearCart", Collections.emptyList());
        known.put("listDishes", Arrays.asList("categoryId"));
        known.put("listCategories", Collections.emptyList());
        known.put("listSetmeals", Arrays.asList("categoryId"));
        known.put("submitOrder", Arrays.asList("payMethod（1微信/2支付宝，默认1）", "remark（备注，可留空）", "addressBookId（不传则自动用默认地址）"));
        known.put("listOrders", Arrays.asList("page", "pageSize"));
        known.put("listAddresses", Collections.emptyList());
        known.put("setDefaultAddress", Arrays.asList("addressId"));
        known.put("addAddress", Arrays.asList("consignee（收货人姓名）", "detail（地址详情，如'龙子湖'）", "phone（手机号，可留空）", "sex（1男/0女，默认1）"));
        known.put("getDefaultAddress", Collections.emptyList());
        known.put("deleteAddress", Arrays.asList("addressName", "addressId"));
        known.put("getDishDetail", Arrays.asList("name（菜名）"));
        known.put("reOrder", Collections.emptyList());
        known.put("recommendDish", Collections.emptyList());
        known.put("search", Arrays.asList("keyword"));
        return known.getOrDefault(toolName, Collections.emptyList());
    }
}
