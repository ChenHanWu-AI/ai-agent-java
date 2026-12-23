package org.example.JAgentFlow.handler;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.JAgentFlow.dto.Result;
import org.example.JAgentFlow.enums.ResultCodeEnum;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@Component
public class JwtAuthenticationFailureHandler implements AuthenticationFailureHandler {

    @Override
    public void onAuthenticationFailure(HttpServletRequest request,
                                        HttpServletResponse response,
                                        AuthenticationException exception) throws IOException, ServletException {

        String message = "登录失败";
        ResultCodeEnum codeEnum = ResultCodeEnum.PASSWORD_ERROR;

        // 判断是什么异常
        if (exception instanceof UsernameNotFoundException) {
            message = "用户不存在";
            codeEnum = ResultCodeEnum.USER_NOT_EXIST;
        } else if (exception instanceof BadCredentialsException) {
            message = "用户名或密码错误";
            codeEnum = ResultCodeEnum.PASSWORD_ERROR;
        } else if (exception instanceof LockedException) {
            message = "账号已锁定";
            codeEnum = ResultCodeEnum.USER_DISABLED;
        } else if (exception instanceof DisabledException) {
            message = "账号已禁用";
            codeEnum = ResultCodeEnum.USER_DISABLED;
        }

        // 返回你的 Result 格式
        Result<String> result = Result.error(codeEnum, message);

        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(new ObjectMapper().writeValueAsString(result));
    }
}