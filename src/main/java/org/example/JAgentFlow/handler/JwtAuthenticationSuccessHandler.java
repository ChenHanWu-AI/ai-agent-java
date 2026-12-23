package org.example.JAgentFlow.handler;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.JAgentFlow.BuiltinTool.JwtUtil;
import org.example.JAgentFlow.dto.LoginResponse;
import org.example.JAgentFlow.dto.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@Component
public class JwtAuthenticationSuccessHandler implements AuthenticationSuccessHandler {

    @Autowired
    private JwtUtil jwtUtil;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                                        HttpServletResponse response,
                                        Authentication authentication) throws IOException, ServletException {

        // 1. 获取用户名
        String username = authentication.getName();

        // 2. 获取用户角色（从UserDetails的Authorities中提取）
        UserDetails userDetails = (UserDetails) authentication.getPrincipal();
        String role = userDetails.getAuthorities().stream()
                .findFirst()
                .map(GrantedAuthority::getAuthority)
                .map(authority -> authority.startsWith("ROLE_") ? authority.substring(5) : authority)
                .orElse("USER");

        // 3. 生成JWT token
        String token = jwtUtil.generateToken(username);

        // 4. 创建登录响应
        LoginResponse loginResponse = new LoginResponse(token, username, role);
        Result<LoginResponse> result = Result.success(loginResponse);

        // 5. 写回JSON
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(new ObjectMapper().writeValueAsString(result));
    }
}