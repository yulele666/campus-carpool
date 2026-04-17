package com.example.campuscarpool.dto;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Data
public class CarpoolListDTO {
    private Integer id;
    private Integer driverId;
    private String driverName;
    private String fromPlace;
    private String toPlace;
    private LocalDateTime departTime;
    private Integer seatsTotal;
    private Integer seatsLeft;
    private BigDecimal price;
    private String remark;
    private Integer status;
    private String distance;      // 距离
    private String duration;      // 预计时间
    private String staticMapUrl;  // 静态地图URL

    public String getFormattedDepartTime() {
        if (departTime == null) return "";
        return departTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
    }
}