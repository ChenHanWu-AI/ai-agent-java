package org.example.JAgentFlow.enums;

import lombok.Getter;

@Getter
public enum ResultCodeEnum {

    // 成功
    SUCCESS(200, "success"),

    // 客户端错误（4xx）
    PARAM_ERROR(400, "参数错误"),
    UNAUTHORIZED(401, "未登录"),
    FORBIDDEN(403, "无权限"),
    NOT_FOUND(404, "资源不存在"),

    // 服务端错误（5xx）
    SERVER_ERROR(500, "服务器内部错误"),
    DB_ERROR(501, "数据库错误"),

    // 业务相关（可自定义）
    USER_NOT_EXIST(1001, "用户不存在"),
    PASSWORD_ERROR(1002, "密码错误"),
    USER_DISABLED(1003, "账号已禁用"),
    TOKEN_EXPIRED(1004, "token已过期"),
    TOKEN_INVALID(1005, "token无效");

    private final Integer code;
    private final String message;

    ResultCodeEnum(Integer code, String message) {
        this.code = code;
        this.message = message;
    }
}