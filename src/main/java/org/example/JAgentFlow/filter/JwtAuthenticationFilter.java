package org.example.JAgentFlow.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.example.JAgentFlow.BuiltinTool.JwtUtil;
import org.example.JAgentFlow.dto.Result;
import org.example.JAgentFlow.enums.ResultCodeEnum;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private UserDetailsService userDetailsService;

    @Autowired
    private ObjectMapper objectMapper;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        // 尝试从请求中获取token
        String token = getTokenFromRequest(request);

        // 如果token存在且有效
        if (token != null && jwtUtil.validateToken(token)) {
            try {
                // 从token中获取用户名
                String username = jwtUtil.getUsernameFromToken(token);

                // 如果上下文还没有认证信息
                if (username != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                    // 加载用户信息
                    UserDetails userDetails = userDetailsService.loadUserByUsername(username);

                    // 创建认证token
                    UsernamePasswordAuthenticationToken authentication =
                            new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());

                    // 设置认证详情
                    authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

                    // 设置到安全上下文
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                }
            } catch (Exception e) {
                // token验证失败，清除上下文
                SecurityContextHolder.clearContext();
                logger.error("JWT token验证失败: " + e.getMessage());
            }
        }

        // 继续过滤器链
        filterChain.doFilter(request, response);
    }

    /**
     * 从请求中提取JWT token
     * 支持从Authorization头提取：Bearer {token}
     */
    private String getTokenFromRequest(HttpServletRequest request) {
        // 从Authorization头获取
        String authHeader = request.getHeader(jwtUtil.getHeader());

        if (authHeader != null && authHeader.startsWith(jwtUtil.getTokenPrefix() + " ")) {
            return authHeader.substring(jwtUtil.getTokenPrefix().length() + 1);
        }

        // 也可以考虑从查询参数获取（用于WebSocket等场景）
        String tokenParam = request.getParameter("token");
        if (tokenParam != null && !tokenParam.trim().isEmpty()) {
            return tokenParam;
        }

        return null;
    }

    /**
     * 返回JWT认证失败的响应
     */
    private void sendAuthenticationError(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json;charset=UTF-8");

        Result<String> result = Result.error(ResultCodeEnum.UNAUTHORIZED, message);
        response.getWriter().write(objectMapper.writeValueAsString(result));
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) throws ServletException {
        // 排除登录路径，因为登录不需要JWT认证
        String path = request.getServletPath();
        return path.startsWith("/auth/login") ||
               path.startsWith("/api/control") || // WebSocket路径
               path.startsWith("/login.html") ||
               path.startsWith("/test.html") ||
               path.startsWith("/js/") ||
               path.startsWith("/css/") ||
               path.startsWith("/static/") ||
               path.startsWith("/webjars/");
    }
}