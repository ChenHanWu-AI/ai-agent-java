package org.example.JAgentFlow.service.impl;

import lombok.ToString;
import org.example.JAgentFlow.entity.User;
import org.example.JAgentFlow.Mapper.UserMapper;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class UserDetailsServiceImpl implements UserDetailsService {

    @Autowired
    private UserMapper userMapper;
    public UserDetailsServiceImpl() {
        System.out.println("========== UserDetailsServiceImpl 实例化 ==========");
        //被实例化了
    }
    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {

        // 1. 参数校验
        if (username == null || username.trim().isEmpty()) {

            throw new UsernameNotFoundException("用户名不能为空");
        }

        // 2. 查数据库
        User user = userMapper.findByUsername(username);
        System.out.println(user.toString());

        // 调试：查看密码原始值
        if (user != null && user.getPassword() != null) {
            System.out.println("从数据库获取的密码原始值: [" + user.getPassword() + "]");
            System.out.println("密码长度: " + user.getPassword().length());
            System.out.println("密码是否以 $2a$ 开头: " + user.getPassword().startsWith("$2a$"));
        }
        // 3. 用户不存在
        if (user == null) {
            throw new UsernameNotFoundException("用户不存在");
        }

        // 4. 返回 UserDetails 对象
        return org.springframework.security.core.userdetails.User.builder()
                .username(user.getUsername())
                .password(user.getPassword())
                .roles(user.getRole())
                .build();
    }
}