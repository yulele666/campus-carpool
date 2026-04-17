package com.example.campuscarpool.service;

import com.example.campuscarpool.entity.User;
import com.example.campuscarpool.mapper.UserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UserService {

    @Autowired
    private UserMapper userMapper;

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    /**
     * 根据用户名查询用户
     */
    public User findByUsername(String username) {
        return userMapper.findByUsername(username);
    }

    /**
     * 注册新用户
     */
    public boolean register(User user) {
        System.out.println("=== UserService.register ===");
        System.out.println("用户名: " + user.getUsername());

        // 检查用户名是否已存在
        User existing = userMapper.findByUsername(user.getUsername());
        if (existing != null) {
            System.out.println("用户名已存在");
            return false;
        }

        // 密码加密
        String encodedPassword = passwordEncoder.encode(user.getPassword());
        user.setPassword(encodedPassword);
        System.out.println("密码已加密");

        // 设置默认值
        user.setCreditScore(100);
        user.setAuthStatus(0);
        user.setStatus(1);
        user.setAvatar("/images/default-avatar.png");

        int result = userMapper.insert(user);
        System.out.println("插入结果: " + result);

        return result > 0;
    }
}