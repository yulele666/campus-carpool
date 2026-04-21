package com.example.campuscarpool.mapper;

import com.example.campuscarpool.dto.CarpoolListDTO;
import com.example.campuscarpool.entity.Carpool;
import org.apache.ibatis.annotations.*;
import com.example.campuscarpool.dto.CarpoolSearchDTO;
import java.util.List;

@Mapper
public interface CarpoolMapper {

    // 查询所有正在招募的拼车（包含发起人姓名）
    @Select("SELECT c.id, c.driver_id, u.username as driver_name, " +
            "c.from_place, c.to_place, c.depart_time, c.seats_total, " +
            "c.seats_left, c.price, c.remark, c.status " +
            "FROM carpool c " +
            "LEFT JOIN user u ON c.driver_id = u.id " +
            "WHERE c.status = 0 ORDER BY c.depart_time ASC")
    @Results(id = "carpoolListResult", value = {
            @Result(column = "id", property = "id"),
            @Result(column = "driver_id", property = "driverId"),
            @Result(column = "driver_name", property = "driverName"),
            @Result(column = "from_place", property = "fromPlace"),
            @Result(column = "to_place", property = "toPlace"),
            @Result(column = "depart_time", property = "departTime"),
            @Result(column = "seats_total", property = "seatsTotal"),
            @Result(column = "seats_left", property = "seatsLeft"),
            @Result(column = "price", property = "price"),
            @Result(column = "remark", property = "remark"),
            @Result(column = "status", property = "status")
    })
    List<CarpoolListDTO> findActiveListWithDriver();

    // 根据ID查询拼车详情（包含发起人姓名）
    @Select("SELECT c.id, c.driver_id, u.username as driver_name, " +
            "c.from_place, c.to_place, c.depart_time, c.seats_total, " +
            "c.seats_left, c.price, c.remark, c.status " +
            "FROM carpool c " +
            "LEFT JOIN user u ON c.driver_id = u.id " +
            "WHERE c.id = #{id}")
    @ResultMap("carpoolListResult")
    CarpoolListDTO getDetailById(Integer id);

    // 根据ID查询拼车（不包含发起人姓名）- 修改这里
    @Select("SELECT id, driver_id, from_place, to_place, depart_time, " +
            "seats_total, seats_left, price, remark, status, create_time, update_time, version " +
            "FROM carpool WHERE id = #{id}")
    @Results(id = "carpoolEntityResult", value = {
            @Result(column = "id", property = "id"),
            @Result(column = "driver_id", property = "driverId"),
            @Result(column = "from_place", property = "fromPlace"),
            @Result(column = "to_place", property = "toPlace"),
            @Result(column = "depart_time", property = "departTime"),
            @Result(column = "seats_total", property = "seatsTotal"),
            @Result(column = "seats_left", property = "seatsLeft"),
            @Result(column = "price", property = "price"),
            @Result(column = "remark", property = "remark"),
            @Result(column = "status", property = "status"),
            @Result(column = "create_time", property = "createTime"),
            @Result(column = "update_time", property = "updateTime"),
            @Result(column = "version", property = "version")
    })
    Carpool getById(Integer id);

    // 查询发起人发布的拼车
    @Select("SELECT id, driver_id, from_place, to_place, depart_time, " +
            "seats_total, seats_left, price, remark, status, create_time, update_time " +
            "FROM carpool WHERE driver_id = #{driverId} ORDER BY create_time DESC")
    @ResultMap("carpoolEntityResult")
    List<Carpool> findByDriverId(Integer driverId);

    // 发布拼车
    @Insert("INSERT INTO carpool(driver_id, from_place, to_place, depart_time, " +
            "seats_total, seats_left, price, remark, status) " +
            "VALUES(#{driverId}, #{fromPlace}, #{toPlace}, #{departTime}, " +
            "#{seatsTotal}, #{seatsLeft}, #{price}, #{remark}, #{status})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Carpool carpool);

    // 更新剩余座位
    @Update("UPDATE carpool SET seats_left = #{seatsLeft}, status = #{status} WHERE id = #{id}")
    int updateSeats(@Param("id") Integer id, @Param("seatsLeft") Integer seatsLeft,
                    @Param("status") Integer status);

    // 取消拼车
    @Update("UPDATE carpool SET status = 4 WHERE id = #{id}")
    int cancel(@Param("id") Integer id);

    // 更新拼车状态
    @Update("UPDATE carpool SET status = #{status} WHERE id = #{id}")
    int updateStatus(@Param("id") Integer id, @Param("status") Integer status);

    // 按条件搜索拼车（包含车主姓名）
    @Select("<script>" +
            "SELECT c.id, c.driver_id, u.username as driver_name, " +
            "c.from_place, c.to_place, c.depart_time, c.seats_total, " +
            "c.seats_left, c.price, c.remark, c.status " +
            "FROM carpool c " +
            "LEFT JOIN user u ON c.driver_id = u.id " +
            "WHERE c.status = 0 " +
            "<if test='fromPlace != null and fromPlace != \"\"'>" +
            " AND c.from_place LIKE CONCAT('%', #{fromPlace}, '%')" +
            "</if>" +
            "<if test='toPlace != null and toPlace != \"\"'>" +
            " AND c.to_place LIKE CONCAT('%', #{toPlace}, '%')" +
            "</if>" +
            "<if test='departDate != null and departDate != \"\"'>" +
            " AND DATE(c.depart_time) = #{departDate}" +
            "</if>" +
            "<if test='minPrice != null'>" +
            " AND c.price >= #{minPrice}" +
            "</if>" +
            "<if test='maxPrice != null'>" +
            " AND c.price &lt;= #{maxPrice}" +
            "</if>" +
            "<choose>" +
            "<when test='sortBy == \"price\"'>" +
            " ORDER BY c.price ASC" +
            "</when>" +
            "<otherwise>" +
            " ORDER BY c.depart_time ASC" +
            "</otherwise>" +
            "</choose>" +
            "</script>")
    List<CarpoolListDTO> searchCarpool(CarpoolSearchDTO searchDTO);

    // 根据ID列表查询拼车
    @Select("<script>" +
            "SELECT c.id, c.driver_id, u.username as driver_name, " +
            "c.from_place, c.to_place, c.depart_time, c.seats_total, " +
            "c.seats_left, c.price, c.remark, c.status " +
            "FROM carpool c " +
            "LEFT JOIN user u ON c.driver_id = u.id " +
            "WHERE c.id IN " +
            "<foreach item='id' collection='ids' open='(' separator=',' close=')'>" +
            "#{id}" +
            "</foreach>" +
            "</script>")
    List<CarpoolListDTO> getCarpoolsByIds(@Param("ids") List<Integer> ids);

    // 查询需要提醒的拼车（状态为已成团或已出发）
    @Select("SELECT * FROM carpool WHERE status IN (1, 2)")
    List<Carpool> findActiveCarpools();

    /**
     * 乐观锁更新座位（防止超卖）
     */
    @Update("UPDATE carpool SET seats_left = #{seatsLeft}, status = #{status}, version = version + 1 " +
            "WHERE id = #{id} AND version = #{version}")
    int updateSeatsWithVersion(@Param("id") Integer id,
                               @Param("seatsLeft") Integer seatsLeft,
                               @Param("status") Integer status,
                               @Param("version") Integer version);
}