package com.example.campuscarpool.service;

import com.example.campuscarpool.dto.CarpoolListDTO;
import com.example.campuscarpool.entity.Carpool;
import com.example.campuscarpool.entity.JoinRecord;
import com.example.campuscarpool.mapper.CarpoolMapper;
import com.example.campuscarpool.mapper.JoinRecordMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.example.campuscarpool.util.AmapUtil;  // 添加这一行
import org.springframework.transaction.annotation.Transactional;
import com.example.campuscarpool.dto.CarpoolSearchDTO;
import java.util.List;
import com.example.campuscarpool.entity.User;
import com.example.campuscarpool.mapper.UserMapper;
import java.util.ArrayList;

@Service
public class CarpoolService {

    @Autowired
    private CarpoolMapper carpoolMapper;

    @Autowired
    private JoinRecordMapper joinRecordMapper;

    // 获取所有正在招募的拼车（包含发起人姓名）
    public List<CarpoolListDTO> getActiveListWithDriver() {
        return carpoolMapper.findActiveListWithDriver();
    }

    // 根据ID获取拼车
    public Carpool getById(Integer id) {
        return carpoolMapper.getById(id);
    }

    // 获取发起人发布的拼车
    public List<Carpool> getByDriverId(Integer driverId) {
        return carpoolMapper.findByDriverId(driverId);
    }

    // 获取拼车详情（包含发起人姓名）
    public CarpoolListDTO getDetailById(Integer id) {
        return carpoolMapper.getDetailById(id);
    }

    // 发布拼车
    @Transactional
    public boolean publish(Carpool carpool) {
        carpool.setSeatsLeft(carpool.getSeatsTotal());
        carpool.setStatus(0);
        return carpoolMapper.insert(carpool) > 0;
    }

    // 取消拼车
    @Transactional
    public boolean cancel(Integer id) {
        return carpoolMapper.cancel(id) > 0;
    }


    // 获取用户加入的拼车（带详情）
    public List<CarpoolListDTO> getJoinedCarpools(Integer userId) {
        System.out.println("=== 查询用户加入的拼车 ===");
        System.out.println("用户ID: " + userId);

        List<JoinRecord> records = joinRecordMapper.findByPassengerId(userId);
        System.out.println("找到加入记录数: " + records.size());

        List<CarpoolListDTO> result = records.stream()
                .map(record -> {
                    System.out.println("查询拼车ID: " + record.getCarpoolId());
                    CarpoolListDTO dto = carpoolMapper.getDetailById(record.getCarpoolId());
                    System.out.println("查询结果: " + (dto != null ? dto.getFromPlace() : "null"));
                    return dto;
                })
                .filter(dto -> dto != null)
                .toList();

        System.out.println("最终返回拼车数: " + result.size());
        return result;
    }

    // 完成行程（只有发起人可以操作）
    @Transactional
    public boolean completeTrip(Integer carpoolId, Integer userId) {
        Carpool carpool = carpoolMapper.getById(carpoolId);
        if (carpool == null) {
            return false;
        }
        // 只有发起人才能完成行程
        if (!carpool.getDriverId().equals(userId)) {
            return false;
        }
        // 只有已出发(2)的拼车才能完成
        if (carpool.getStatus() != 2) {
            return false;
        }
        return carpoolMapper.updateStatus(carpoolId, 3) > 0;  // 3 = 已完成
    }

    // 更新拼车状态
    @Transactional
    public boolean updateStatus(Integer carpoolId, Integer status) {
        return carpoolMapper.updateStatus(carpoolId, status) > 0;
    }

    // 完成行程（用于评价）
    @Transactional
    public boolean completeTrip(Integer carpoolId) {
        // 更新拼车状态为已完成(3)
        return carpoolMapper.updateStatus(carpoolId, 3) > 0;
    }

    // 搜索拼车
    public List<CarpoolListDTO> searchCarpool(CarpoolSearchDTO searchDTO) {
        return carpoolMapper.searchCarpool(searchDTO);
    }


    @Autowired
    private AmapUtil amapUtil;

    public CarpoolListDTO getDetailWithMap(Integer id) {
        CarpoolListDTO dto = carpoolMapper.getDetailById(id);
        if (dto != null) {
            // 获取距离和预计时间
            AmapUtil.DistanceInfo info = amapUtil.getDistance(dto.getFromPlace(), dto.getToPlace());
            if (info != null) {
                dto.setDistance(info.distance);
                dto.setDuration(info.duration);
            }
            // 获取静态地图URL
            dto.setStaticMapUrl(amapUtil.getStaticMapUrl(dto.getFromPlace(), dto.getToPlace()));
        }
        return dto;
    }


    @Autowired
    private MessageService messageService;

    // 加入拼车
    @Transactional
    public boolean joinCarpool(Integer carpoolId, Integer passengerId) {
        Carpool carpool = carpoolMapper.getById(carpoolId);
        if (carpool == null) {
            return false;
        }

        Integer seatsLeft = carpool.getSeatsLeft();
        if (seatsLeft == null || seatsLeft <= 0) {
            return false;
        }

        if (carpool.getDriverId().equals(passengerId)) {
            return false;
        }

        int exists = joinRecordMapper.countByCarpoolAndPassenger(carpoolId, passengerId);
        if (exists > 0) {
            return false;
        }

        int newSeatsLeft = seatsLeft - 1;
        int newStatus = newSeatsLeft == 0 ? 1 : 0;
        int updateResult = carpoolMapper.updateSeats(carpoolId, newSeatsLeft, newStatus);

        if (updateResult > 0) {
            JoinRecord record = new JoinRecord();
            record.setCarpoolId(carpoolId);
            record.setPassengerId(passengerId);
            joinRecordMapper.insert(record);

            // 获取乘客姓名
            User passenger = userMapper.getById(passengerId);

            // 发送加入申请通知给车主
            messageService.sendJoinRequest(carpool.getDriverId(), passengerId, carpoolId, passenger.getUsername());

            return true;
        }
        return false;
    }

    @Autowired
    private UserMapper userMapper;
    // 确认乘客加入
    @Transactional
    public boolean confirmPassenger(Integer recordId, Integer driverId) {
        JoinRecord record = joinRecordMapper.getById(recordId);
        if (record == null) {
            return false;
        }

        Carpool carpool = carpoolMapper.getById(record.getCarpoolId());
        if (carpool == null || !carpool.getDriverId().equals(driverId)) {
            return false;
        }

        // 更新记录状态为已确认
        int result = joinRecordMapper.updateStatus(recordId, 1);
        if (result > 0) {
            // 获取司机姓名
            User driver = userMapper.getById(driverId);

            // 发送确认通知给乘客
            messageService.sendJoinConfirm(record.getPassengerId(), carpool.getId(), driver.getUsername());

            return true;
        }
        return false;
    }


    // 根据ID列表获取拼车详情
    public List<CarpoolListDTO> getCarpoolsByIds(List<Integer> ids) {
        if (ids == null || ids.isEmpty()) {
            return new ArrayList<>();
        }
        return carpoolMapper.getCarpoolsByIds(ids);
    }

}