package org.example.JAgentFlow.tool;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.JAgentFlow.tool.RajHttpHelper.HttpResult;
import org.example.JAgentFlow.tool.ToolInterface.JTool;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 外卖系统（Raj-main）全部工具。
 * 加新工具 = 加一个 @JTool 方法，ToolRegistry 自动扫描注册，AI 提示词自动更新。
 */
@Component
public class RajTools {

    // ==================== 菜品浏览 ====================

    @JTool(name = "listDishes", desc = "浏览菜品列表，可按分类筛选",
            tags = {"菜品", "查询"})
    public static String listDishes(Map<String, Object> args) {
        RajHttpHelper http = (RajHttpHelper) args.get("_httpHelper");
        String baseUrl = str(args, "_baseUrl", "http://localhost:8081");
        String cookie = str(args, "_rajcookie", "");

        String categoryId = str(args, "categoryId", "");
        String path = "/dish/list";
        if (!categoryId.isEmpty()) path += "?categoryId=" + categoryId;

        HttpResult r = http.get(baseUrl, path, cookie);
        return formatDishList(r, "菜品");
    }

    @JTool(name = "listCategories", desc = "浏览菜品分类列表",
            tags = {"分类", "查询"})
    public static String listCategories(Map<String, Object> args) {
        RajHttpHelper http = (RajHttpHelper) args.get("_httpHelper");
        String baseUrl = str(args, "_baseUrl", "http://localhost:8081");
        String cookie = str(args, "_rajcookie", "");

        HttpResult r = http.get(baseUrl, "/category/list", cookie);
        return formatCategoryList(r);
    }

    @JTool(name = "listSetmeals", desc = "浏览套餐列表，可按分类筛选",
            tags = {"套餐", "查询"})
    public static String listSetmeals(Map<String, Object> args) {
        RajHttpHelper http = (RajHttpHelper) args.get("_httpHelper");
        String baseUrl = str(args, "_baseUrl", "http://localhost:8081");
        String cookie = str(args, "_rajcookie", "");

        String categoryId = str(args, "categoryId", "");
        String path = "/setmeal/list";
        if (!categoryId.isEmpty()) path += "?categoryId=" + categoryId;

        HttpResult r = http.get(baseUrl, path, cookie);
        return formatDishList(r, "套餐");
    }

    // ==================== 购物车 ====================

    @JTool(name = "addToShoppingCart", desc = "添加菜品/套餐到购物车。只需提供菜名即可，工具会自动查找菜品ID",
            tags = {"购物车", "写入"})
    public static String addToShoppingCart(Map<String, Object> args) {
        RajHttpHelper http = (RajHttpHelper) args.get("_httpHelper");
        String baseUrl = str(args, "_baseUrl", "http://localhost:8081");
        String cookie = str(args, "_rajcookie", "");

        String dishId = str(args, "dishId", "");
        String setmealId = str(args, "setmealId", "");
        String name = str(args, "name", "");
        String image = str(args, "image", "");
        int quantity = num(args, "amount", 1); // AI 的 amount 参数实际是数量
        double price = 0; // 菜品价格（分）

        // 如果没有 dishId/套餐ID 但有菜名，自动去菜品列表里查找
        if (dishId.isEmpty() && setmealId.isEmpty() && !name.isEmpty()) {
            System.out.println("🔍 自动查找菜品: [" + name + "], cookie=" + cookie);
            System.out.println("   请求: " + baseUrl + "/dish/list");
            HttpResult listResult = http.get(baseUrl, "/dish/list", cookie);
            System.out.println("   响应 HTTP: " + listResult.code + ", body长度=" + listResult.body.length());
            if (!listResult.isOk()) {
                if (listResult.code == 401) {
                    return "[FAILURE] 未登录外卖系统，请先在浏览器打开 localhost:8081 登录";
                }
                return "[FAILURE] 获取菜品列表失败: HTTP " + listResult.code + " — 请确认已在浏览器登录外卖系统";
            }
            // 额外检查 body 里的 code 字段（防止 HTTP 200 但业务失败）
            if (listResult.body != null && listResult.body.contains("\"code\":0")) {
                if (listResult.body.contains("NOTLOGIN")) {
                    return "[FAILURE] 外卖系统登录已过期，请先在浏览器打开 localhost:8081 重新登录";
                }
                return "[FAILURE] 获取菜品列表失败: " + listResult.body.substring(0, Math.min(100, listResult.body.length()));
            }
            List<String> foundNames = new ArrayList<>();
            try {
                ObjectMapper mapper = new ObjectMapper();
                JsonNode root = mapper.readTree(listResult.body);
                JsonNode data = root.get("data");
                if (data != null && data.isArray()) {
                    for (JsonNode dish : data) {
                        String dishName = dish.has("name") ? dish.get("name").asText() : "";
                        foundNames.add(dishName);
                        if (dishName.contains(name) || name.contains(dishName)) {
                            dishId = dish.has("id") ? dish.get("id").asText() : "";
                            image = dish.has("image") ? dish.get("image").asText() : "";
                            name = dishName;
                            price = dish.has("price") ? dish.get("price").asDouble() : 0;
                            System.out.println("✅ 找到匹配: " + name + " → dishId=" + dishId + ", price=" + price);
                            break;
                        }
                    }
                }
            } catch (Exception e) {
                System.out.println("⚠️ 解析菜品列表失败: " + e.getMessage());
            }
            if (dishId.isEmpty()) {
                String found = foundNames.isEmpty() ? "空" : String.join("、", foundNames.subList(0, Math.min(5, foundNames.size())));
                return "[FAILURE] 未找到菜品「" + name + "」。数据库中前5个菜品: " + found;
            }
        }

        if (dishId.isEmpty() && setmealId.isEmpty()) {
            return "[FAILURE] 请指定菜品名称（如：name=辣子鸡）";
        }

        // ShoppingCart.amount 是价格（元，前端存的就是元）。数量由控制器固定为1。
        double amountInYuan = price / 100.0;
        String body = String.format(
                "{\"amount\":%.2f,\"dishFlavor\":\"%s\",\"dishId\":\"%s\",\"setmealId\":\"%s\",\"image\":\"%s\",\"name\":\"%s\"}",
                amountInYuan,
                str(args, "dishFlavor", ""),
                dishId, setmealId,
                image,
                name
        );

        System.out.println("=== 添加购物车 x" + quantity + " ===");
        System.out.println("请求体: " + body);

        // 控制器每次调用 number+1，要加 N 个就调 N 次
        for (int i = 0; i < quantity; i++) {
            HttpResult r = http.post(baseUrl, "/shoppingCart/add", cookie, body);
            if (!isSuccess(r)) {
                if (r.code == 401 || r.code == 403) {
                    return "[FAILURE] 未登录外卖系统，请在浏览器中先登录 Raj-main";
                }
                return failMsg(r, "第" + (i + 1) + "次添加");
            }
        }
        return "[SUCCESS] 已加入购物车: " + name + " ×" + quantity + " (¥" + String.format("%.2f", amountInYuan) + "/件)";
    }

    @JTool(name = "getCart", desc = "查看当前购物车内容",
            tags = {"购物车", "查询"})
    public static String getCart(Map<String, Object> args) {
        RajHttpHelper http = (RajHttpHelper) args.get("_httpHelper");
        String baseUrl = str(args, "_baseUrl", "http://localhost:8081");
        String cookie = str(args, "_rajcookie", "");

        HttpResult r = http.get(baseUrl, "/shoppingCart/list", cookie);
        return formatCartList(r);
    }

    @JTool(name = "removeFromCart", desc = "减少或删除购物车中的菜品/套餐。如果不知道dishId，可以先调getCart查购物车",
            tags = {"购物车", "写入"})
    public static String removeFromCart(Map<String, Object> args) {
        RajHttpHelper http = (RajHttpHelper) args.get("_httpHelper");
        String baseUrl = str(args, "_baseUrl", "http://localhost:8081");
        String cookie = str(args, "_rajcookie", "");
        String dishId = str(args, "dishId", "");
        String setmealId = str(args, "setmealId", "");
        String name = str(args, "name", "");

        // 没有ID但有菜名 → 从购物车中查找匹配的
        if (dishId.isEmpty() && setmealId.isEmpty() && !name.isEmpty()) {
            HttpResult cartResult = http.get(baseUrl, "/shoppingCart/list", cookie);
            if (cartResult.isOk()) {
                try {
                    ObjectMapper mapper = new ObjectMapper();
                    JsonNode root = mapper.readTree(cartResult.body);
                    JsonNode data = root.get("data");
                    if (data != null && data.isArray()) {
                        for (JsonNode item : data) {
                            String itemName = item.has("name") ? item.get("name").asText() : "";
                            if (itemName.contains(name) || name.contains(itemName)) {
                                dishId = item.has("dishId") && !item.get("dishId").isNull()
                                        ? item.get("dishId").asText() : "";
                                setmealId = item.has("setmealId") && !item.get("setmealId").isNull()
                                        ? item.get("setmealId").asText() : "";
                                break;
                            }
                        }
                    }
                } catch (Exception e) {
                    System.out.println("⚠️ 解析购物车失败: " + e.getMessage());
                }
            }
        }

        String body = String.format("{\"dishId\":\"%s\",\"setmealId\":\"%s\"}", dishId, setmealId);
        HttpResult r = http.post(baseUrl, "/shoppingCart/sub", cookie, body);
        return format(r, "移除购物车");
    }

    @JTool(name = "clearCart", desc = "清空购物车",
            tags = {"购物车", "写入"})
    public static String clearCart(Map<String, Object> args) {
        RajHttpHelper http = (RajHttpHelper) args.get("_httpHelper");
        String baseUrl = str(args, "_baseUrl", "http://localhost:8081");
        String cookie = str(args, "_rajcookie", "");

        HttpResult r = http.delete(baseUrl, "/shoppingCart/clean", cookie);
        return format(r, "清空购物车");
    }

    // ==================== 订单 ====================

    @JTool(name = "submitOrder", desc = "提交订单。payMethod=1微信/2支付宝。addressBookId和addressName都可以不传，系统自动用默认地址",
            tags = {"订单", "写入"})
    public static String submitOrder(Map<String, Object> args) {
        RajHttpHelper http = (RajHttpHelper) args.get("_httpHelper");
        String baseUrl = str(args, "_baseUrl", "http://localhost:8081");
        String cookie = str(args, "_rajcookie", "");
        String addressBookId = str(args, "addressBookId", "");
        String addressName = str(args, "addressName", "");

        // 没有地址ID但有地址名 → 自动查找
        if (addressBookId.isEmpty() && !addressName.isEmpty()) {
            System.out.println("🔍 自动查找地址: " + addressName);
            HttpResult addrResult = http.get(baseUrl, "/addressBook/list", cookie);
            if (addrResult.isOk()) {
                try {
                    ObjectMapper mapper = new ObjectMapper();
                    JsonNode root = mapper.readTree(addrResult.body);
                    JsonNode data = root.get("data");
                    if (data != null && data.isArray()) {
                        for (JsonNode addr : data) {
                            String detail = addr.has("detail") ? addr.get("detail").asText("") : "";
                            String consignee = addr.has("consignee") ? addr.get("consignee").asText("") : "";
                            String full = consignee + detail;
                            if (full.contains(addressName) || addressName.contains(detail)
                                    || addressName.contains(consignee)) {
                                addressBookId = addr.has("id") ? addr.get("id").asText() : "";
                                System.out.println("✅ 找到地址: " + full + " → id=" + addressBookId);
                                break;
                            }
                        }
                    }
                } catch (Exception e) {
                    System.out.println("⚠️ 解析地址失败: " + e.getMessage());
                }
            }
            if (addressBookId.isEmpty()) {
                return "[FAILURE] 未找到包含「" + addressName + "」的地址";
            }
        }

        // 连地址名也没有 → 自动获取默认地址
        if (addressBookId.isEmpty() && addressName.isEmpty()) {
            System.out.println("🔍 未指定地址，自动查找默认地址");
            HttpResult addrResult = http.get(baseUrl, "/addressBook/default", cookie);
            if (addrResult.isOk()) {
                try {
                    ObjectMapper mapper = new ObjectMapper();
                    JsonNode root = mapper.readTree(addrResult.body);
                    JsonNode data = root.get("data");
                    if (data != null && !data.isNull() && data.has("id")) {
                        addressBookId = data.get("id").asText();
                        System.out.println("✅ 使用默认地址: id=" + addressBookId);
                    }
                } catch (Exception e) {
                    System.out.println("⚠️ 解析默认地址失败: " + e.getMessage());
                }
            }
        }

        if (addressBookId.isEmpty()) {
            return "[FAILURE] 没有收货地址，请先添加地址";
        }

        String body = String.format(
                "{\"remark\":\"%s\",\"payMethod\":%d,\"addressBookId\":\"%s\"}",
                str(args, "remark", ""),
                num(args, "payMethod", 1),
                addressBookId
        );

        System.out.println("=== 提交订单 ===");
        System.out.println("请求体: " + body);

        HttpResult r = http.post(baseUrl, "/order/submit", cookie, body);
        if (!isSuccess(r)) return failMsg(r, "提交订单");
        return "[SUCCESS] 订单已提交";
    }

    @JTool(name = "listOrders", desc = "查看我的订单列表",
            tags = {"订单", "查询"})
    public static String listOrders(Map<String, Object> args) {
        RajHttpHelper http = (RajHttpHelper) args.get("_httpHelper");
        String baseUrl = str(args, "_baseUrl", "http://localhost:8081");
        String cookie = str(args, "_rajcookie", "");

        int page = num(args, "page", 1);
        int pageSize = num(args, "pageSize", 10);
        String path = "/order/userPage?page=" + page + "&pageSize=" + pageSize;

        HttpResult r = http.get(baseUrl, path, cookie);
        return formatOrderList(r);
    }

    // ==================== 地址管理 ====================

    @JTool(name = "listAddresses", desc = "查看我的收货地址列表",
            tags = {"地址", "查询"})
    public static String listAddresses(Map<String, Object> args) {
        RajHttpHelper http = (RajHttpHelper) args.get("_httpHelper");
        String baseUrl = str(args, "_baseUrl", "http://localhost:8081");
        String cookie = str(args, "_rajcookie", "");

        HttpResult r = http.get(baseUrl, "/addressBook/list", cookie);
        return formatAddressList(r);
    }

    @JTool(name = "setDefaultAddress", desc = "设置默认收货地址",
            tags = {"地址", "写入"})
    public static String setDefaultAddress(Map<String, Object> args) {
        RajHttpHelper http = (RajHttpHelper) args.get("_httpHelper");
        String baseUrl = str(args, "_baseUrl", "http://localhost:8081");
        String cookie = str(args, "_rajcookie", "");

        String addressId = str(args, "addressId", "");
        if (addressId.isEmpty()) {
            return "[FAILURE] 地址ID不能为空";
        }

        HttpResult r = http.get(baseUrl, "/addressBook/default?id=" + addressId, cookie);
        return format(r, "设置默认地址");
    }

    // -- 新增：地址写操作

    @JTool(name = "addAddress", desc = "添加收货地址。用户说'送到XXX'时调用。consignee填用户称呼，detail填地址详情，phone可留空，sex默认1",
            tags = {"地址", "写入"})
    public static String addAddress(Map<String, Object> args) {
        RajHttpHelper http = (RajHttpHelper) args.get("_httpHelper");
        String baseUrl = str(args, "_baseUrl", "http://localhost:8081");
        String cookie = str(args, "_rajcookie", "");

        String body = String.format(
                "{\"consignee\":\"%s\",\"phone\":\"%s\",\"detail\":\"%s\",\"sex\":\"%s\",\"label\":\"%s\"}",
                str(args, "consignee", ""),
                str(args, "phone", ""),
                str(args, "detail", ""),
                str(args, "sex", "1"),
                str(args, "label", "公司")
        );

        System.out.println("=== 添加地址 ===");
        System.out.println("请求体: " + body);

        HttpResult r = http.post(baseUrl, "/addressBook", cookie, body);
        if (!isSuccess(r)) return failMsg(r, "添加地址");
        return "[SUCCESS] 地址已添加: " + str(args, "consignee", "") + " " + str(args, "detail", "");
    }

    @JTool(name = "getDefaultAddress", desc = "查看默认收货地址",
            tags = {"地址", "查询"})
    public static String getDefaultAddress(Map<String, Object> args) {
        RajHttpHelper http = (RajHttpHelper) args.get("_httpHelper");
        String baseUrl = str(args, "_baseUrl", "http://localhost:8081");
        String cookie = str(args, "_rajcookie", "");

        HttpResult r = http.get(baseUrl, "/addressBook/default", cookie);
        if (!r.isOk()) return format(r, "默认地址");
        try {
            ObjectMapper mapper = new ObjectMapper();
            JsonNode root = mapper.readTree(r.body);
            JsonNode data = root.get("data");
            if (data == null || data.isNull()) return "[SUCCESS] 未设置默认地址";
            String info = String.format("📍 %s %s — %s (ID:%s)",
                    data.has("consignee") ? data.get("consignee").asText() : "?",
                    data.has("phone") ? data.get("phone").asText() : "",
                    data.has("detail") ? data.get("detail").asText() : "",
                    data.has("id") ? data.get("id").asText() : "");
            return "[SUCCESS] " + info;
        } catch (Exception e) {
            return format(r, "默认地址");
        }
    }

    @JTool(name = "deleteAddress", desc = "删除收货地址。可按地址ID或地址名（自动查找匹配）删除",
            tags = {"地址", "写入"})
    public static String deleteAddress(Map<String, Object> args) {
        RajHttpHelper http = (RajHttpHelper) args.get("_httpHelper");
        String baseUrl = str(args, "_baseUrl", "http://localhost:8081");
        String cookie = str(args, "_rajcookie", "");
        String addressId = str(args, "addressId", "");
        String addressName = str(args, "addressName", "");

        // 没有ID但有地址名 → 自动查找
        if (addressId.isEmpty() && !addressName.isEmpty()) {
            HttpResult listResult = http.get(baseUrl, "/addressBook/list", cookie);
            if (listResult.isOk()) {
                try {
                    ObjectMapper mapper = new ObjectMapper();
                    JsonNode root = mapper.readTree(listResult.body);
                    JsonNode data = root.get("data");
                    if (data != null && data.isArray()) {
                        for (JsonNode addr : data) {
                            String full = (addr.has("detail") ? addr.get("detail").asText() : "")
                                    + (addr.has("consignee") ? addr.get("consignee").asText() : "");
                            if (full.contains(addressName)) {
                                addressId = addr.has("id") ? addr.get("id").asText() : "";
                                break;
                            }
                        }
                    }
                } catch (Exception ignored) {}
            }
        }
        if (addressId.isEmpty()) return "[FAILURE] 未找到匹配的地址";

        HttpResult r = http.delete(baseUrl, "/addressBook?ids=" + addressId, cookie);
        return format(r, "删除地址");
    }

    // -- 新增：菜品详情 & 再来一单

    @JTool(name = "getDishDetail", desc = "查看菜品详情和可选口味。需要提供菜名（自动查找ID）",
            tags = {"菜品", "查询"})
    public static String getDishDetail(Map<String, Object> args) {
        RajHttpHelper http = (RajHttpHelper) args.get("_httpHelper");
        String baseUrl = str(args, "_baseUrl", "http://localhost:8081");
        String cookie = str(args, "_rajcookie", "");
        String name = str(args, "name", "");
        String dishId = str(args, "dishId", "");

        // 没有ID就查列表匹配
        if (dishId.isEmpty() && !name.isEmpty()) {
            HttpResult listResult = http.get(baseUrl, "/dish/list", cookie);
            if (listResult.isOk()) {
                try {
                    ObjectMapper mapper = new ObjectMapper();
                    JsonNode data = mapper.readTree(listResult.body).get("data");
                    if (data != null && data.isArray()) {
                        for (JsonNode d : data) {
                            String dn = d.has("name") ? d.get("name").asText() : "";
                            if (dn.contains(name) || name.contains(dn)) {
                                dishId = d.has("id") ? d.get("id").asText() : "";
                                break;
                            }
                        }
                    }
                } catch (Exception ignored) {}
            }
        }
        if (dishId.isEmpty()) return "[FAILURE] 未找到菜品「" + name + "」";

        HttpResult r = http.get(baseUrl, "/dish/" + dishId, cookie);
        if (!r.isOk()) return format(r, "菜品详情");
        try {
            ObjectMapper mapper = new ObjectMapper();
            JsonNode root = mapper.readTree(r.body);
            JsonNode data = root.get("data");
            if (data == null) return "[SUCCESS] 暂无详情";

            StringBuilder sb = new StringBuilder();
            sb.append("🍽️ ").append(data.has("name") ? data.get("name").asText() : "?");
            double price = data.has("price") ? data.get("price").asDouble() / 100 : 0;
            sb.append(" — ¥").append(String.format("%.2f", price)).append("\n");
            if (data.has("description") && !data.get("description").asText().isEmpty()) {
                sb.append("  描述: ").append(data.get("description").asText()).append("\n");
            }
            JsonNode flavors = data.get("flavors");
            if (flavors != null && flavors.isArray() && flavors.size() > 0) {
                sb.append("  可选口味:\n");
                for (JsonNode f : flavors) {
                    sb.append("    • ").append(f.has("name") ? f.get("name").asText() : "?")
                            .append(": ").append(f.has("value") ? f.get("value").asText() : "").append("\n");
                }
            }
            return "[SUCCESS]\n" + sb;
        } catch (Exception e) {
            return format(r, "菜品详情");
        }
    }

    @JTool(name = "reOrder", desc = "再来一单。根据最近订单重新下单",
            tags = {"订单", "写入"})
    public static String reOrder(Map<String, Object> args) {
        RajHttpHelper http = (RajHttpHelper) args.get("_httpHelper");
        String baseUrl = str(args, "_baseUrl", "http://localhost:8081");
        String cookie = str(args, "_rajcookie", "");

        HttpResult r = http.post(baseUrl, "/order/again", cookie, "{}");
        if (!isSuccess(r)) return failMsg(r, "再来一单");
        return "[SUCCESS] 已重新下单";
    }

    // -- 新增：智能推荐

    @JTool(name = "recommendDish", desc = "根据历史订单智能推荐一个菜品并加入购物车。无需参数",
            tags = {"推荐", "购物车"})
    public static String recommendDish(Map<String, Object> args) {
        RajHttpHelper http = (RajHttpHelper) args.get("_httpHelper");
        String baseUrl = str(args, "_baseUrl", "http://localhost:8081");
        String cookie = str(args, "_rajcookie", "");

        // 1. 查历史订单，统计点过的菜
        java.util.Set<String> historyNames = new java.util.LinkedHashSet<>();
        HttpResult orderResult = http.get(baseUrl, "/order/userPage?page=1&pageSize=50", cookie);
        if (orderResult.isOk()) {
            try {
                ObjectMapper mapper = new ObjectMapper();
                JsonNode root = mapper.readTree(orderResult.body);
                JsonNode records = root.get("data");
                if (records != null && records.has("records")) records = records.get("records");
                if (records != null && records.isArray()) {
                    for (JsonNode order : records) {
                        JsonNode details = order.get("orderDetails");
                        if (details != null && details.isArray()) {
                            for (JsonNode d : details) {
                                if (d.has("name")) historyNames.add(d.get("name").asText());
                            }
                        }
                    }
                }
            } catch (Exception ignored) {}
        }

        // 2. 查菜品列表
        HttpResult dishResult = http.get(baseUrl, "/dish/list", cookie);
        if (!dishResult.isOk()) return format(dishResult, "菜品列表");

        String chosenName = "", chosenId = "", chosenImage = "";
        double chosenPrice = 0;
        try {
            ObjectMapper mapper = new ObjectMapper();
            JsonNode data = mapper.readTree(dishResult.body).get("data");
            if (data == null || !data.isArray() || data.size() == 0)
                return "[FAILURE] 暂无可用菜品";

            // 优先从历史点过的菜里选，否则随机
            for (JsonNode dish : data) {
                if (dish.has("status") && dish.get("status").asInt() == 0) continue; // 跳过停售
                String dName = dish.has("name") ? dish.get("name").asText() : "";
                if (historyNames.contains(dName)) {
                    chosenName = dName;
                    chosenId = dish.has("id") ? dish.get("id").asText() : "";
                    chosenImage = dish.has("image") ? dish.get("image").asText() : "";
                    chosenPrice = dish.has("price") ? dish.get("price").asDouble() : 0;
                    break;
                }
            }
            // 历史里没找到 → 随机挑一个在售的
            if (chosenId.isEmpty()) {
                java.util.List<JsonNode> available = new java.util.ArrayList<>();
                for (JsonNode dish : data) {
                    if (dish.has("status") && dish.get("status").asInt() == 0) continue;
                    available.add(dish);
                }
                if (available.isEmpty()) return "[FAILURE] 没有在售菜品";
                int idx = new java.util.Random().nextInt(available.size());
                JsonNode pick = available.get(idx);
                chosenName = pick.has("name") ? pick.get("name").asText() : "";
                chosenId = pick.has("id") ? pick.get("id").asText() : "";
                chosenImage = pick.has("image") ? pick.get("image").asText() : "";
                chosenPrice = pick.has("price") ? pick.get("price").asDouble() : 0;
            }
        } catch (Exception e) {
            return "[FAILURE] 推荐异常: " + e.getMessage();
        }

        // 3. 加入购物车
        double amountYuan = chosenPrice / 100.0;
        String body = String.format(
                "{\"amount\":%.2f,\"dishFlavor\":\"\",\"dishId\":\"%s\",\"setmealId\":\"\",\"image\":\"%s\",\"name\":\"%s\"}",
                amountYuan, chosenId, chosenImage, chosenName
        );

        System.out.println("🎯 推荐菜品: " + chosenName + " (¥" + String.format("%.2f", amountYuan) + ")");
        HttpResult r = http.post(baseUrl, "/shoppingCart/add", cookie, body);
        if (!isSuccess(r)) return failMsg(r, "加入购物车");
        String source = historyNames.contains(chosenName) ? "根据你的历史订单" : "随机";
        return "[SUCCESS] " + source + "推荐: " + chosenName + " ×1 (¥" + String.format("%.2f", amountYuan) + ") 已加入购物车";
    }

    // ==================== 辅助方法 ====================

    private static String str(Map<String, Object> args, String key, String defaultVal) {
        Object v = args.get(key);
        return v != null ? v.toString() : defaultVal;
    }

    private static int num(Map<String, Object> args, String key, int defaultVal) {
        Object v = args.get(key);
        return v instanceof Number ? ((Number) v).intValue() : defaultVal;
    }

    // HTTP 200 且 body 中 code 非 0 才算真正成功
    private static boolean isSuccess(HttpResult r) {
        return r.isOk() && (r.body == null || !r.body.contains("\"code\":0"));
    }

    private static String failMsg(HttpResult r, String label) {
        if (!r.isOk()) {
            if (r.code == 401 || r.code == 403) return "[FAILURE] 未登录外卖系统";
            return "[FAILURE] " + r;
        }
        String msg = label + "失败";
        int idx = r.body.indexOf("\"msg\":\"");
        if (idx > 0) {
            int start = idx + 7;
            int end = r.body.indexOf("\"", start);
            if (end > start) msg = r.body.substring(start, end);
        }
        return "[FAILURE] " + msg;
    }

    private static String format(HttpResult r, String label) {
        if (!isSuccess(r)) return failMsg(r, label);
        return "[SUCCESS] " + label + " → " + r.body;
    }

    // ---- 格式化输出 ----

    private static String formatDishList(HttpResult r, String type) {
        if (!r.isOk()) return format(r, type + "列表");
        try {
            ObjectMapper mapper = new ObjectMapper();
            JsonNode root = mapper.readTree(r.body);
            JsonNode data = root.get("data");
            if (data == null || !data.isArray() || data.size() == 0) return "[SUCCESS] 暂无" + type;

            StringBuilder sb = new StringBuilder("📋 " + type + "列表（共" + data.size() + "个）：\n");
            for (JsonNode item : data) {
                String name = item.has("name") ? item.get("name").asText() : "无名称";
                double price = item.has("price") ? item.get("price").asDouble() / 100 : 0;
                String id = item.has("id") ? item.get("id").asText() : "";
                String status = "";
                if (item.has("status") && item.get("status").asInt() == 0) status = " [已停售]";
                sb.append("  • ").append(name).append(status)
                        .append(" — ¥").append(String.format("%.2f", price))
                        .append(" (ID:").append(id).append(")\n");
            }
            return "[SUCCESS]\n" + sb;
        } catch (Exception e) {
            return format(r, type + "列表");
        }
    }

    private static String formatCategoryList(HttpResult r) {
        if (!r.isOk()) return format(r, "分类列表");
        try {
            ObjectMapper mapper = new ObjectMapper();
            JsonNode root = mapper.readTree(r.body);
            JsonNode data = root.get("data");
            if (data == null || !data.isArray() || data.size() == 0) return "[SUCCESS] 暂无分类";

            StringBuilder sb = new StringBuilder("📂 分类列表：\n");
            for (JsonNode item : data) {
                sb.append("  • ").append(item.has("name") ? item.get("name").asText() : "无名称");
                if (item.has("id")) sb.append(" (ID:").append(item.get("id").asText()).append(")");
                sb.append("\n");
            }
            return "[SUCCESS]\n" + sb;
        } catch (Exception e) {
            return format(r, "分类列表");
        }
    }

    private static String formatCartList(HttpResult r) {
        if (!r.isOk()) return format(r, "购物车");
        try {
            ObjectMapper mapper = new ObjectMapper();
            JsonNode root = mapper.readTree(r.body);
            JsonNode data = root.get("data");
            if (data == null || !data.isArray() || data.size() == 0) return "[SUCCESS] 购物车是空的";

            StringBuilder sb = new StringBuilder("🛒 购物车（共" + data.size() + "项）：\n");
            double total = 0;
            for (JsonNode item : data) {
                String name = item.has("name") ? item.get("name").asText() : "未知";
                int num = item.has("number") ? item.get("number").asInt() : 0;
                double price = item.has("amount") ? item.get("amount").asDouble() : 0;
                sb.append("  • ").append(name).append(" ×").append(num)
                        .append("  ¥").append(String.format("%.2f", price * num)).append("\n");
                total += price * num;
            }
            sb.append("  💰 合计：¥").append(String.format("%.2f", total));
            return "[SUCCESS]\n" + sb;
        } catch (Exception e) {
            return format(r, "购物车");
        }
    }

    private static String formatAddressList(HttpResult r) {
        if (!r.isOk()) return format(r, "地址列表");
        try {
            ObjectMapper mapper = new ObjectMapper();
            JsonNode root = mapper.readTree(r.body);
            JsonNode data = root.get("data");
            if (data == null || !data.isArray() || data.size() == 0) return "[SUCCESS] 暂无收货地址";

            StringBuilder sb = new StringBuilder("📍 收货地址：\n");
            for (JsonNode addr : data) {
                String id = addr.has("id") ? addr.get("id").asText() : "";
                String name = addr.has("consignee") ? addr.get("consignee").asText() : "未知";
                String phone = addr.has("phone") ? addr.get("phone").asText() : "";
                String detail = addr.has("detail") ? addr.get("detail").asText() : "";
                int isDefault = addr.has("isDefault") ? addr.get("isDefault").asInt() : 0;
                sb.append("  • ").append(name).append(" ").append(phone).append(" — ").append(detail)
                        .append(" (ID:").append(id).append(")");
                if (isDefault == 1) sb.append(" ⭐默认");
                sb.append("\n");
            }
            return "[SUCCESS]\n" + sb;
        } catch (Exception e) {
            return format(r, "地址列表");
        }
    }

    private static String formatOrderList(HttpResult r) {
        if (!r.isOk()) return format(r, "订单列表");
        try {
            ObjectMapper mapper = new ObjectMapper();
            JsonNode root = mapper.readTree(r.body);
            JsonNode data = root.get("data");
            // 订单接口可能是分页结构
            JsonNode records = data != null && data.has("records") ? data.get("records") : data;
            if (records == null || !records.isArray() || records.size() == 0) return "[SUCCESS] 暂无订单";

            StringBuilder sb = new StringBuilder("📦 订单列表（共" + records.size() + "单）：\n");
            for (JsonNode order : records) {
                String id = order.has("id") ? order.get("id").asText() : "";
                String time = order.has("orderTime") ? order.get("orderTime").asText() : "";
                double amount = order.has("amount") ? order.get("amount").asDouble() / 100 : 0;
                int status = order.has("status") ? order.get("status").asInt() : 0;
                String statusStr = switch (status) {
                    case 1 -> "待付款";
                    case 2 -> "待配送";
                    case 3 -> "配送中";
                    case 4 -> "已完成";
                    default -> "未知";
                };
                sb.append("  • 订单#").append(id).append(" — ¥").append(String.format("%.2f", amount))
                        .append(" — ").append(statusStr).append(" — ").append(time).append("\n");
            }
            return "[SUCCESS]\n" + sb;
        } catch (Exception e) {
            return format(r, "订单列表");
        }
    }
}
