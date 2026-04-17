package com.example.campuscarpool.mapper;

import com.example.campuscarpool.entity.Review;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface ReviewMapper {

    // 添加评价
    @Insert("INSERT INTO review(carpool_id, from_user_id, to_user_id, rating, content) " +
            "VALUES(#{carpoolId}, #{fromUserId}, #{toUserId}, #{rating}, #{content})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Review review);

    // 查询用户收到的评价
    @Select("SELECT * FROM review WHERE to_user_id = #{userId} ORDER BY create_time DESC")
    List<Review> findByToUserId(Integer userId);

    // 查询拼车的评价
    @Select("SELECT * FROM review WHERE carpool_id = #{carpoolId}")
    List<Review> findByCarpoolId(Integer carpoolId);

    // 检查是否已评价过
    @Select("SELECT COUNT(*) FROM review WHERE carpool_id = #{carpoolId} " +
            "AND from_user_id = #{fromUserId} AND to_user_id = #{toUserId}")
    int countByCarpoolAndUsers(@Param("carpoolId") Integer carpoolId,
                               @Param("fromUserId") Integer fromUserId,
                               @Param("toUserId") Integer toUserId);
}