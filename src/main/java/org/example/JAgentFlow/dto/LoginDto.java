package org.example.JAgentFlow.dto;

import lombok.Data;

@Data  // 这一个注解 = 下面5个注解的总和
public class LoginDto {
    private String username;
    private String password;
}
