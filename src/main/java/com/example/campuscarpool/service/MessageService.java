package com.example.campuscarpool.service;

import com.example.campuscarpool.entity.Message;
import com.example.campuscarpool.mapper.MessageMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class MessageService {

    @Autowired
    private MessageMapper messageMapper;

    // 发送系统消息
    public void sendSystemMessage(Integer toUserId, String content) {
        Message message = new Message();
        message.setToUserId(toUserId);
        message.setContent(content);
        message.setType("system");
        messageMapper.insert(message);
    }

    // 发送加入申请通知（给车主）
    public void sendJoinRequest(Integer driverId, Integer passengerId, Integer carpoolId, String passengerName) {
        Message message = new Message();
        message.setFromUserId(passengerId);
        message.setToUserId(driverId);
        message.setCarpoolId(carpoolId);
        message.setContent(passengerName + " 申请加入您的拼车");
        message.setType("join_request");
        messageMapper.insert(message);
    }

    // 发送加入确认通知（给乘客）
    public void sendJoinConfirm(Integer passengerId, Integer carpoolId, String driverName) {
        Message message = new Message();
        message.setToUserId(passengerId);
        message.setCarpoolId(carpoolId);
        message.setContent(driverName + " 已确认您加入拼车");
        message.setType("join_confirm");
        messageMapper.insert(message);
    }

    // 发送行程提醒
    public void sendReminder(Integer userId, Integer carpoolId, String messageContent) {
        Message message = new Message();
        message.setToUserId(userId);
        message.setCarpoolId(carpoolId);
        message.setContent(messageContent);
        message.setType("reminder");
        messageMapper.insert(message);
    }

    // 获取用户未读消息
    public List<Message> getUnreadMessages(Integer userId) {
        return messageMapper.findUnreadByUserId(userId);
    }

    // 获取用户所有消息
    public List<Message> getAllMessages(Integer userId) {
        return messageMapper.findByUserId(userId);
    }

    // 标记消息为已读
    public boolean markAsRead(Integer messageId) {
        return messageMapper.markAsRead(messageId) > 0;
    }

    // 标记所有消息为已读
    public boolean markAllAsRead(Integer userId) {
        return messageMapper.markAllAsRead(userId) > 0;
    }

    // 删除消息
    public boolean deleteMessage(Integer messageId) {
        return messageMapper.delete(messageId) > 0;
    }
}