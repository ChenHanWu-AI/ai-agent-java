package org.example.JAgentFlow;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Date;

@SpringBootTest
class WebChatDemoApplicationTests {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void contextLoads() throws IOException {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        String encodedPassword = encoder.encode("123456");
        System.out.println("加密后的密码: " + encodedPassword);
    }

    @Test
    @org.springframework.transaction.annotation.Transactional
    void createTestUser() {
        System.out.println("开始创建测试用户...");

        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        String encodedPassword = encoder.encode("123456");
        System.out.println("加密后的密码: " + encodedPassword);

        // 检查用户是否已存在
        String checkSql = "SELECT COUNT(*) FROM user WHERE username = ?";
        Integer count = jdbcTemplate.queryForObject(checkSql, Integer.class, "test");

        if (count != null && count > 0) {
            // 更新用户密码
            String updateSql = "UPDATE user SET password = ?, updated_time = ? WHERE username = ?";
            int updated = jdbcTemplate.update(updateSql, encodedPassword, new Date(), "test");
            System.out.println("用户test已存在，更新密码。影响行数: " + updated);
        } else {
            // 插入新用户
            String insertSql = "INSERT INTO user (username, password, email, role, created_time, updated_time) VALUES (?, ?, ?, ?, ?, ?)";
            int inserted = jdbcTemplate.update(insertSql,
                "test",
                encodedPassword,
                "test@jagentflow.com",
                "USER",
                new Date(),
                new Date());
            System.out.println("创建用户test成功。影响行数: " + inserted);
        }

        System.out.println("测试用户创建完成！");
    }
}


