package com.example.campuscarpool.mapper;

import com.example.campuscarpool.entity.Message;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface MessageMapper {

    // 插入消息
    @Insert("INSERT INTO message(from_user_id, to_user_id, carpool_id, content, type) " +
            "VALUES(#{fromUserId}, #{toUserId}, #{carpoolId}, #{content}, #{type})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Message message);

    // 查询用户未读消息
    @Select("SELECT * FROM message WHERE to_user_id = #{userId} AND is_read = 0 ORDER BY create_time DESC")
    List<Message> findUnreadByUserId(Integer userId);

    // 查询用户所有消息
    @Select("SELECT * FROM message WHERE to_user_id = #{userId} ORDER BY create_time DESC")
    List<Message> findByUserId(Integer userId);

    // 标记消息为已读
    @Update("UPDATE message SET is_read = 1 WHERE id = #{id}")
    int markAsRead(Integer id);

    // 标记用户所有消息为已读
    @Update("UPDATE message SET is_read = 1 WHERE to_user_id = #{userId} AND is_read = 0")
    int markAllAsRead(Integer userId);

    // 删除消息
    @Delete("DELETE FROM message WHERE id = #{id}")
    int delete(Integer id);
}