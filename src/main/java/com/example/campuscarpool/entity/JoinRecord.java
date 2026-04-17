package com.example.campuscarpool.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class JoinRecord {
    private Integer id;
    private Integer carpoolId;
    private Integer passengerId;
    private Integer status;     // 0:待确认 1:已确认 2:已取消 3:已完成
    private LocalDateTime joinTime;
    private LocalDateTime confirmTime;
}