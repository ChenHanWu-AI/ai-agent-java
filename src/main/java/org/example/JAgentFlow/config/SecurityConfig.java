package org.example.JAgentFlow.config;

import org.example.JAgentFlow.filter.JwtAuthenticationFilter;
import org.example.JAgentFlow.filter.JsonUsernamePasswordAuthenticationFilter;
import org.example.JAgentFlow.handler.JwtAuthenticationFailureHandler;
import org.example.JAgentFlow.handler.JwtAuthenticationSuccessHandler;
import org.example.JAgentFlow.service.impl.UserDetailsServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Autowired
    private UserDetailsServiceImpl userDetailsService;

    @Autowired
    private JwtAuthenticationSuccessHandler successHandler;

    @Autowired
    private JwtAuthenticationFailureHandler failureHandler;

    @Autowired
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, AuthenticationManager authenticationManager) throws Exception {

        JsonUsernamePasswordAuthenticationFilter jsonFilter =
                new JsonUsernamePasswordAuthenticationFilter();

        jsonFilter.setAuthenticationManager(authenticationManager);
        jsonFilter.setAuthenticationSuccessHandler(successHandler);
        jsonFilter.setAuthenticationFailureHandler(failureHandler);
        jsonFilter.setFilterProcessesUrl("/auth/login");

        http
                .userDetailsService(userDetailsService)
                .securityContext(context ->
                        context.requireExplicitSave(false)
                )
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/auth/login").permitAll()
                        .requestMatchers("/api/control/**").permitAll()
                        .requestMatchers( "/login.html","/test.html",
                                "/js/**","/auth/test", "/css/**", "/static/**", "/webjars/**").permitAll()
                        .anyRequest().authenticated()
                )



                .csrf(csrf -> csrf.disable())
                .cors(cors -> {})

                // 添加JWT认证过滤器，在登录过滤器之前执行
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                // 添加JSON登录过滤器，替换默认的UsernamePasswordAuthenticationFilter
                .addFilterAt(jsonFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }
}