package com.example.campuscarpool.config;

import com.example.campuscarpool.entity.Carpool;
import com.example.campuscarpool.entity.JoinRecord;
import com.example.campuscarpool.mapper.CarpoolMapper;
import com.example.campuscarpool.mapper.JoinRecordMapper;
import com.example.campuscarpool.service.MessageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
@EnableScheduling
public class ScheduleConfig {

    @Autowired
    private CarpoolMapper carpoolMapper;

    @Autowired
    private JoinRecordMapper joinRecordMapper;

    @Autowired
    private MessageService messageService;

    // 每分钟执行一次，检查需要提醒的拼车
    @Scheduled(cron = "0 * * * * ?")
    public void checkDepartureReminder() {
        System.out.println("=== 执行发车提醒检查 ===");

        // 获取状态为已成团(1)或已出发(2)的拼车
        List<Carpool> carpoolList = carpoolMapper.findActiveCarpools();

        for (Carpool carpool : carpoolList) {
            LocalDateTime departTime = carpool.getDepartTime();
            LocalDateTime now = LocalDateTime.now();

            // 计算时间差（分钟）
            long minutesUntilDepart = java.time.Duration.between(now, departTime).toMinutes();

            // 距离发车还有30分钟
            if (minutesUntilDepart == 30) {
                System.out.println("发送发车提醒，拼车ID: " + carpool.getId());

                // 给车主发消息
                messageService.sendReminder(
                        carpool.getDriverId(),
                        carpool.getId(),
                        "您的拼车即将在30分钟后出发，请准时到达出发地点"
                );

                // 给所有乘客发消息（直接使用已有的 findByCarpoolId 方法）
                List<JoinRecord> passengers = joinRecordMapper.findByCarpoolId(carpool.getId());
                for (JoinRecord passenger : passengers) {
                    messageService.sendReminder(
                            passenger.getPassengerId(),
                            carpool.getId(),
                            "您参与的拼车即将在30分钟后出发，请准时到达出发地点"
                    );
                }
            }
        }
    }
}