package com.example.campuscarpool.mapper;

import com.example.campuscarpool.entity.Favorite;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface FavoriteMapper {

    // 添加收藏
    @Insert("INSERT INTO favorite(user_id, carpool_id) VALUES(#{userId}, #{carpoolId})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Favorite favorite);

    // 取消收藏
    @Delete("DELETE FROM favorite WHERE user_id = #{userId} AND carpool_id = #{carpoolId}")
    int delete(@Param("userId") Integer userId, @Param("carpoolId") Integer carpoolId);

    // 检查是否已收藏
    @Select("SELECT COUNT(*) FROM favorite WHERE user_id = #{userId} AND carpool_id = #{carpoolId}")
    int isFavorited(@Param("userId") Integer userId, @Param("carpoolId") Integer carpoolId);

    // 获取用户收藏的拼车ID列表
    @Select("SELECT carpool_id FROM favorite WHERE user_id = #{userId} ORDER BY create_time DESC")
    List<Integer> findFavoriteCarpoolIds(Integer userId);
}