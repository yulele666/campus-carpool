package com.example.campuscarpool.mapper;

import com.example.campuscarpool.entity.User;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface UserMapper {

    @Select("SELECT * FROM user WHERE id = #{id}")
    User getById(Integer id);

    @Select("SELECT * FROM user WHERE username = #{username}")
    User findByUsername(String username);

    @Select("SELECT * FROM user ORDER BY id")
    List<User> getAll();

    @Insert("INSERT INTO user(username, password, email, phone, real_name, student_id, " +
            "avatar, credit_score, auth_status, status) " +
            "VALUES(#{username}, #{password}, #{email}, #{phone}, #{realName}, #{studentId}, " +
            "#{avatar}, #{creditScore}, #{authStatus}, #{status})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(User user);

    @Update("UPDATE user SET username=#{username}, email=#{email}, phone=#{phone}, " +
            "real_name=#{realName}, student_id=#{studentId}, avatar=#{avatar}, " +
            "credit_score=#{creditScore}, auth_status=#{authStatus}, " +
            "status=#{status} WHERE id=#{id}")
    int update(User user);

    @Update("UPDATE user SET credit_score = #{creditScore} WHERE id = #{id}")
    int updateCreditScore(@Param("id") Integer id, @Param("creditScore") Integer creditScore);

    @Delete("DELETE FROM user WHERE id = #{id}")
    int delete(Integer id);
}