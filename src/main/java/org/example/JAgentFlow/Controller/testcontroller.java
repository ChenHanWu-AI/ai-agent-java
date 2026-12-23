package org.example.JAgentFlow.Controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.RestController;

@RequestMapping
@RestController

public class testcontroller {

    @GetMapping("/auth/test")
    public String test(Authentication authentication,
                       HttpServletRequest request) {

        System.out.println("Cookie = " + request.getHeader("Cookie"));

        HttpSession session = request.getSession(false);

        if(session == null){
            System.out.println("Session = null");
            return "未登录(Session不存在)";
        }

        System.out.println("SessionID = " + session.getId());

        Object context = session.getAttribute("SPRING_SECURITY_CONTEXT");

        System.out.println("SecurityContext = " + context);

        System.out.println("Authentication = " + authentication);

        if(authentication == null){
            return "未登录";
        }

        return "当前用户: " + authentication.getName();
    }
}
