package com.example.campuscarpool.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class Message {
    private Integer id;
    private Integer fromUserId;
    private Integer toUserId;
    private Integer carpoolId;
    private String content;
    private String type;      // system, join_request, join_confirm, reminder
    private Integer isRead;    // 0:未读, 1:已读
    private LocalDateTime createTime;
}