package org.example.JAgentFlow.Controller;

import org.example.JAgentFlow.BuiltinTool.JwtUtil;
import org.example.JAgentFlow.dto.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class AuthTestController {

    @Autowired
    private JwtUtil jwtUtil;

    /**
     * 测试受保护的端点 - 需要JWT认证
     */
    @GetMapping("/protected")
    public Result<String> protectedEndpoint(Authentication authentication) {
        if (authentication == null) {
            return Result.error(401, "未认证");
        }
        return Result.success("访问受保护端点成功，当前用户: " + authentication.getName());
    }

    /**
     * 测试公开端点 - 不需要认证
     */
    @GetMapping("/public")
    public Result<String> publicEndpoint() {
        return Result.success("这是一个公开端点");
    }

    /**
     * 测试JWT工具类是否正常工作
     */
    @GetMapping("/test-jwt")
    public Result<String> testJwt(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        // 测试JwtUtil配置
        StringBuilder result = new StringBuilder();
        result.append("JWT配置检查:\n");
        result.append("- Secret配置: ").append(jwtUtil.getSecret() != null ? "已配置" : "未配置").append("\n");
        result.append("- 过期时间: ").append(jwtUtil.getExpiration()).append("ms\n");
        result.append("- Header名称: ").append(jwtUtil.getHeader()).append("\n");
        result.append("- Token前缀: ").append(jwtUtil.getTokenPrefix()).append("\n");

        // 测试token生成
        String testToken = jwtUtil.generateToken("testuser");
        result.append("\nToken生成测试:\n");
        result.append("- 生成Token: ").append(testToken != null ? "成功" : "失败").append("\n");

        if (testToken != null) {
            boolean isValid = jwtUtil.validateToken(testToken);
            String username = jwtUtil.getUsernameFromToken(testToken);
            result.append("- Token验证: ").append(isValid ? "有效" : "无效").append("\n");
            result.append("- 提取用户名: ").append(username).append("\n");
        }

        return Result.success(result.toString());
    }

    /**
     * 获取当前用户信息
     */
    @GetMapping("/user-info")
    public Result<String> getUserInfo(Authentication authentication) {
        if (authentication == null) {
            return Result.error(401, "未登录");
        }
        String username = authentication.getName();
        String authorities = authentication.getAuthorities().toString();
        return Result.success("用户名: " + username + ", 权限: " + authorities);
    }
}