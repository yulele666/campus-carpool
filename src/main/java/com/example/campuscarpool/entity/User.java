package com.example.campuscarpool.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class User {
    private Integer id;
    private String username;
    private String password;
    private String email;
    private String phone;
    private String realName;
    private String studentId;
    private String avatar;
    private Integer creditScore;     // 信誉分
    private Integer authStatus;      // 0:未认证 1:学生认证 2:发起人认证
    private String driverLicense;
    private String carBrand;
    private String carPlate;
    private LocalDateTime createTime;
    private Integer status;           // 1:正常 0:禁用

    // 非数据库字段
    private String roleName;
}