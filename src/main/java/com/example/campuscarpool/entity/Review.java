package com.example.campuscarpool.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class Review {
    private Integer id;
    private Integer carpoolId;
    private Integer fromUserId;
    private Integer toUserId;
    private Integer rating;
    private String content;
    private LocalDateTime createTime;
}