package org.example.JAgentFlow.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.util.Map;

public class JsonUsernamePasswordAuthenticationFilter extends UsernamePasswordAuthenticationFilter {

    @Override
    public Authentication attemptAuthentication(
            HttpServletRequest request,
            HttpServletResponse response) {

        System.out.println("Cookie: " + request.getHeader("Cookie"));
        System.out.println("Session ID: " + request.getSession().getId());

        //判断一下是不是json，不是就交给默认filter
        if (request.getContentType() != null &&
                request.getContentType().contains("application/json")) {

            try {

                ObjectMapper mapper = new ObjectMapper();

                Map<String,String> map =
                        mapper.readValue(request.getInputStream(), Map.class);

                String username = map.get("username");
                String password = map.get("password");

                UsernamePasswordAuthenticationToken authRequest =
                        new UsernamePasswordAuthenticationToken(username, password);

                setDetails(request, authRequest);

                return this.getAuthenticationManager().authenticate(authRequest);

            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }

        return super.attemptAuthentication(request, response);
    }
}