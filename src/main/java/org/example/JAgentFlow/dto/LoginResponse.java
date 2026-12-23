package org.example.JAgentFlow.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 登录响应DTO
 * 登录成功后返回给前端的数据
 */
@Data                    // 生成 getter/setter/toString/equals/hashCode
@NoArgsConstructor      // 生成无参构造方法
@AllArgsConstructor     // 生成全参构造方法
public class LoginResponse {

    /**
     * JWT令牌
     * 前端需要保存这个token，后续请求放在请求头中
     */
    private String token;

    /**
     * 用户名
     */
    private String username;

    /**
     * 用户角色
     * 例如：ADMIN（管理员）、USER（普通用户）
     */
    private String role;

    // 如果你不想用 @AllArgsConstructor，也可以手动写构造方法：
    // public LoginResponse(String token, String username, String role) {
    //     this.token = token;
    //     this.username = username;
    //     this.role = role;
    // }
}