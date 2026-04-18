package com.example.campuscarpool.service;

import com.example.campuscarpool.dto.CarpoolListDTO;
import com.example.campuscarpool.entity.Carpool;
import com.example.campuscarpool.entity.JoinRecord;
import com.example.campuscarpool.entity.User;
import com.example.campuscarpool.mapper.CarpoolMapper;
import com.example.campuscarpool.mapper.JoinRecordMapper;
import com.example.campuscarpool.mapper.UserMapper;
import com.example.campuscarpool.util.AmapUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.example.campuscarpool.dto.CarpoolSearchDTO;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
public class CarpoolService {

    @Autowired
    private CarpoolMapper carpoolMapper;

    @Autowired
    private JoinRecordMapper joinRecordMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private MessageService messageService;

    @Autowired
    private AmapUtil amapUtil;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    // 缓存Key前缀
    private static final String CACHE_KEY_ACTIVE_LIST = "carpool:active:list";
    private static final String CACHE_KEY_DETAIL = "carpool:detail:";
    private static final String CACHE_KEY_SEARCH = "carpool:search:";

    // ========== 原有方法（加缓存） ==========

    /**
     * 获取所有正在招募的拼车（带缓存）
     */
    public List<CarpoolListDTO> getActiveListWithDriver() {
        // 1. 从Redis获取
        List<CarpoolListDTO> list = (List<CarpoolListDTO>) redisTemplate.opsForValue().get(CACHE_KEY_ACTIVE_LIST);

        if (list == null) {
            // 2. 缓存未命中，查数据库
            list = carpoolMapper.findActiveListWithDriver();
            // 3. 写入缓存，5分钟过期
            if (list != null && !list.isEmpty()) {
                redisTemplate.opsForValue().set(CACHE_KEY_ACTIVE_LIST, list, 5, TimeUnit.MINUTES);
            }
        }
        return list;
    }

    /**
     * 获取拼车详情（带缓存）
     */
    public CarpoolListDTO getDetailById(Integer id) {
        String key = CACHE_KEY_DETAIL + id;
        CarpoolListDTO dto = (CarpoolListDTO) redisTemplate.opsForValue().get(key);

        if (dto == null) {
            dto = carpoolMapper.getDetailById(id);
            if (dto != null) {
                redisTemplate.opsForValue().set(key, dto, 10, TimeUnit.MINUTES);
            }
        }
        return dto;
    }

    /**
     * 发布拼车（删除缓存）
     */
    @Transactional
    public boolean publish(Carpool carpool) {
        carpool.setSeatsLeft(carpool.getSeatsTotal());
        carpool.setStatus(0);
        int result = carpoolMapper.insert(carpool);

        if (result > 0) {
            // 删除缓存，让下次查询重新加载
            clearCache();
        }
        return result > 0;
    }

    /**
     * 取消拼车（删除缓存）
     */
    @Transactional
    public boolean cancel(Integer id) {
        int result = carpoolMapper.cancel(id);
        if (result > 0) {
            clearCache();
            redisTemplate.delete(CACHE_KEY_DETAIL + id);
        }
        return result > 0;
    }

    /**
     * 更新拼车状态（删除缓存）
     */
    @Transactional
    public boolean updateStatus(Integer carpoolId, Integer status) {
        int result = carpoolMapper.updateStatus(carpoolId, status);
        if (result > 0) {
            clearCache();
            redisTemplate.delete(CACHE_KEY_DETAIL + carpoolId);
        }
        return result > 0;
    }

    /**
     * 搜索拼车（带缓存，按参数）
     */
    public List<CarpoolListDTO> searchCarpool(CarpoolSearchDTO searchDTO) {
        // 根据搜索参数生成缓存key
        String cacheKey = CACHE_KEY_SEARCH + searchDTO.hashCode();
        List<CarpoolListDTO> result = (List<CarpoolListDTO>) redisTemplate.opsForValue().get(cacheKey);

        if (result == null) {
            result = carpoolMapper.searchCarpool(searchDTO);
            if (result != null && !result.isEmpty()) {
                redisTemplate.opsForValue().set(cacheKey, result, 3, TimeUnit.MINUTES);
            }
        }
        return result;
    }

    /**
     * 加入拼车（乐观锁防超卖）
     */
    @Transactional
    public boolean joinCarpool(Integer carpoolId, Integer passengerId) {
        // 最多重试3次
        int maxRetry = 3;
        for (int retry = 0; retry < maxRetry; retry++) {
            // 1. 查询当前拼车信息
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

            // 2. 乐观锁更新（注意：你的Mapper需要加version字段）
            // 注意：如果你的carpool表没有version字段，需要先执行ALTER TABLE添加
            int updateResult = carpoolMapper.updateSeatsWithVersion(carpoolId, seatsLeft - 1,
                    (seatsLeft - 1 == 0) ? 1 : 0, carpool.getVersion());

            if (updateResult > 0) {
                // 更新成功
                JoinRecord record = new JoinRecord();
                record.setCarpoolId(carpoolId);
                record.setPassengerId(passengerId);
                joinRecordMapper.insert(record);

                User passenger = userMapper.getById(passengerId);
                messageService.sendJoinRequest(carpool.getDriverId(), passengerId, carpoolId, passenger.getUsername());

                // 删除缓存
                clearCache();
                redisTemplate.delete(CACHE_KEY_DETAIL + carpoolId);

                return true;
            }

            // 更新失败，重试前短暂等待
            if (retry < maxRetry - 1) {
                try { Thread.sleep(10); } catch (InterruptedException e) {}
            }
        }
        return false;
    }

    /**
     * 清除列表相关缓存
     */
    private void clearCache() {
        redisTemplate.delete(CACHE_KEY_ACTIVE_LIST);
        // 注意：搜索缓存无法全部清除，可以设置较短过期时间
    }

    // ========== 以下是你原有的其他方法（保持不变） ==========

    public Carpool getById(Integer id) {
        return carpoolMapper.getById(id);
    }

    public List<Carpool> getByDriverId(Integer driverId) {
        return carpoolMapper.findByDriverId(driverId);
    }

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

    @Transactional
    public boolean completeTrip(Integer carpoolId, Integer userId) {
        Carpool carpool = carpoolMapper.getById(carpoolId);
        if (carpool == null) {
            return false;
        }
        if (!carpool.getDriverId().equals(userId)) {
            return false;
        }
        if (carpool.getStatus() != 2) {
            return false;
        }
        boolean result = carpoolMapper.updateStatus(carpoolId, 3) > 0;
        if (result) {
            clearCache();
            redisTemplate.delete(CACHE_KEY_DETAIL + carpoolId);
        }
        return result;
    }

    @Transactional
    public boolean completeTrip(Integer carpoolId) {
        boolean result = carpoolMapper.updateStatus(carpoolId, 3) > 0;
        if (result) {
            clearCache();
            redisTemplate.delete(CACHE_KEY_DETAIL + carpoolId);
        }
        return result;
    }

    public CarpoolListDTO getDetailWithMap(Integer id) {
        CarpoolListDTO dto = getDetailById(id);  // 使用带缓存的方法
        if (dto != null) {
            AmapUtil.DistanceInfo info = amapUtil.getDistance(dto.getFromPlace(), dto.getToPlace());
            if (info != null) {
                dto.setDistance(info.distance);
                dto.setDuration(info.duration);
            }
            dto.setStaticMapUrl(amapUtil.getStaticMapUrl(dto.getFromPlace(), dto.getToPlace()));
        }
        return dto;
    }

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

        int result = joinRecordMapper.updateStatus(recordId, 1);
        if (result > 0) {
            User driver = userMapper.getById(driverId);
            messageService.sendJoinConfirm(record.getPassengerId(), carpool.getId(), driver.getUsername());
            return true;
        }
        return false;
    }

    public List<CarpoolListDTO> getCarpoolsByIds(List<Integer> ids) {
        if (ids == null || ids.isEmpty()) {
            return new ArrayList<>();
        }
        return carpoolMapper.getCarpoolsByIds(ids);
    }
}