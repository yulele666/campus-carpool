package com.example.campuscarpool.mapper;

import com.example.campuscarpool.entity.JoinRecord;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface JoinRecordMapper {

    // 添加加入记录
    @Insert("INSERT INTO join_record(carpool_id, passenger_id, status) " +
            "VALUES(#{carpoolId}, #{passengerId}, 0)")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(JoinRecord record);

    // 查询用户加入的拼车记录
    @Select("SELECT * FROM join_record WHERE passenger_id = #{passengerId} AND status != 2")
    List<JoinRecord> findByPassengerId(Integer passengerId);

    // 查询拼车的加入记录
    @Select("SELECT * FROM join_record WHERE carpool_id = #{carpoolId}")
    List<JoinRecord> findByCarpoolId(Integer carpoolId);

    // 更新记录状态
    @Update("UPDATE join_record SET status = #{status}, confirm_time = NOW() " +
            "WHERE id = #{id}")
    int updateStatus(@Param("id") Integer id, @Param("status") Integer status);

    // 检查是否已加入
    @Select("SELECT COUNT(*) FROM join_record WHERE carpool_id = #{carpoolId} " +
            "AND passenger_id = #{passengerId} AND status != 2")
    int countByCarpoolAndPassenger(@Param("carpoolId") Integer carpoolId,
                                   @Param("passengerId") Integer passengerId);

    @Select("SELECT * FROM join_record WHERE id = #{id}")
    JoinRecord getById(Integer id);


}