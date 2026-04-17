package com.example.campuscarpool.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class CarpoolSearchDTO {
    private String fromPlace;      // 出发地
    private String toPlace;        // 目的地
    private String departDate;     // 出发日期（yyyy-MM-dd）
    private Double minPrice;       // 最低价格
    private Double maxPrice;       // 最高价格
    private String sortBy;         // 排序方式: time, price
    private Integer page;          // 页码
    private Integer size;          // 每页大小
}