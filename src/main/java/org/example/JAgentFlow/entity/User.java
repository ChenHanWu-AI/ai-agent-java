package org.example.JAgentFlow.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.util.Date;

@Data  // Lombok注解，生成getter/setter
@TableName("user")  // 指定数据库表名
public class User {

    @TableId(type = IdType.AUTO)  // 主键，自增
    private Long id;

    @TableField("username")  // 用户名，唯一
    private String username;

    @TableField("password")  // 密码（加密后）
    private String password;

    @TableField("email")     // 邮箱
    private String email;

    @TableField("role")      // 角色：USER/ADMIN
    private String role;

    @TableField(value = "created_time", fill = FieldFill.INSERT)  // 创建时间，插入时自动填充
    private Date createdTime;

    @TableField(value = "updated_time", fill = FieldFill.INSERT_UPDATE)  // 更新时间，插入更新时自动填充
    private Date updatedTime;
}