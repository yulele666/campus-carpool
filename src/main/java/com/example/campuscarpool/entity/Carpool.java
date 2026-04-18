package com.example.campuscarpool.entity;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Data
public class Carpool {
    private Integer id;
    private Integer driverId;           // 发起人ID
    private String fromPlace;           // 出发地
    private String toPlace;             // 目的地
    private LocalDateTime departTime;   // 出发时间
    private Integer seatsTotal;         // 总座位数
    private Integer seatsLeft;          // 剩余座位
    private BigDecimal price;           // 人均价格
    private String remark;              // 备注说明
    private Integer status;             // 0:招募中 1:已成团 2:已出发 3:已完成 4:已取消
    private LocalDateTime createTime;   // 发布时间
    private LocalDateTime updateTime;   // 更新时间
    private Integer version;  // 乐观锁版本号

    // 添加格式化时间的方法
    public String getFormattedDepartTime() {
        if (departTime == null) return "";
        return departTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
    }

}