package org.example.JAgentFlow.config;

import org.example.JAgentFlow.Mapper.UserMapper;
import org.example.JAgentFlow.entity.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Date;

@Component
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(name = "app.init-demo-users", havingValue = "true")
public class InitData implements CommandLineRunner {

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) throws Exception {
        System.out.println("开始初始化测试用户数据...");

        // 检查test用户是否已存在
        User existingUser = userMapper.findByUsername("test");

        if (existingUser != null) {
            // 更新密码为BCrypt加密的123456
            String encodedPassword = passwordEncoder.encode("123456");
            existingUser.setPassword(encodedPassword);
            existingUser.setUpdatedTime(new Date());
            userMapper.updateById(existingUser);
            System.out.println("测试用户test已存在，密码已更新为BCrypt加密的123456");
        } else {
            // 创建新用户
            User testUser = new User();
            testUser.setUsername("test");
            testUser.setPassword(passwordEncoder.encode("123456"));
            testUser.setEmail("test@jagentflow.com");
            testUser.setRole("USER");
            testUser.setCreatedTime(new Date());
            testUser.setUpdatedTime(new Date());

            userMapper.insert(testUser);
            System.out.println("测试用户test创建成功，用户名：test，密码：123456（BCrypt加密）");
        }

        // 检查和修复admin用户的密码格式
        User adminUser = userMapper.findByUsername("admin");
        if (adminUser != null) {
            String currentPassword = adminUser.getPassword();

            // 检查密码格式是否正确
            if (currentPassword.startsWith("$2a$2a$")) {
                System.out.println("检测到admin用户密码格式错误（重复$2a$前缀），正在修复...");
                // 正确的密码应该是123456的BCrypt编码
                String correctPassword = passwordEncoder.encode("123456");
                adminUser.setPassword(correctPassword);
                adminUser.setUpdatedTime(new Date());
                userMapper.updateById(adminUser);
                System.out.println("admin用户密码已修复为正确的BCrypt格式");
            } else if (currentPassword.startsWith("$2a$10$")) {
                System.out.println("admin用户密码格式正确");
            } else {
                System.out.println("admin用户密码格式未知，建议重置");
            }
        } else {
            System.out.println("admin用户不存在，如需创建请手动添加");
        }

        System.out.println("测试用户初始化完成！");
    }
}