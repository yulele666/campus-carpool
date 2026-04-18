package com.example.campuscarpool.service;

import com.example.campuscarpool.entity.Message;
import com.example.campuscarpool.mapper.MessageMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.concurrent.CompletableFuture;

@Service
public class MessageService {

    @Autowired
    private MessageMapper messageMapper;

    /**
     * 异步发送系统消息
     */
    @Async
    public CompletableFuture<Void> sendSystemMessageAsync(Integer toUserId, String content) {
        Message message = new Message();
        message.setToUserId(toUserId);
        message.setContent(content);
        message.setType("system");
        messageMapper.insert(message);
        return CompletableFuture.completedFuture(null);
    }

    /**
     * 同步发送系统消息（保留原方法）
     */
    public void sendSystemMessage(Integer toUserId, String content) {
        Message message = new Message();
        message.setToUserId(toUserId);
        message.setContent(content);
        message.setType("system");
        messageMapper.insert(message);
    }

    /**
     * 异步发送加入申请通知（给车主）
     */
    @Async
    public CompletableFuture<Void> sendJoinRequest(Integer driverId, Integer passengerId, Integer carpoolId, String passengerName) {
        Message message = new Message();
        message.setFromUserId(passengerId);
        message.setToUserId(driverId);
        message.setCarpoolId(carpoolId);
        message.setContent(passengerName + " 申请加入您的拼车");
        message.setType("join_request");
        messageMapper.insert(message);
        return CompletableFuture.completedFuture(null);
    }

    /**
     * 异步发送加入确认通知（给乘客）
     */
    @Async
    public CompletableFuture<Void> sendJoinConfirm(Integer passengerId, Integer carpoolId, String driverName) {
        Message message = new Message();
        message.setToUserId(passengerId);
        message.setCarpoolId(carpoolId);
        message.setContent(driverName + " 已确认您加入拼车");
        message.setType("join_confirm");
        messageMapper.insert(message);
        return CompletableFuture.completedFuture(null);
    }

    /**
     * 异步发送行程提醒
     */
    @Async
    public CompletableFuture<Void> sendReminder(Integer userId, Integer carpoolId, String messageContent) {
        Message message = new Message();
        message.setToUserId(userId);
        message.setCarpoolId(carpoolId);
        message.setContent(messageContent);
        message.setType("reminder");
        messageMapper.insert(message);
        return CompletableFuture.completedFuture(null);
    }

    // ========== 以下是原有同步方法（保留，可选择性使用） ==========

    public List<Message> getUnreadMessages(Integer userId) {
        return messageMapper.findUnreadByUserId(userId);
    }

    public List<Message> getAllMessages(Integer userId) {
        return messageMapper.findByUserId(userId);
    }

    public boolean markAsRead(Integer messageId) {
        return messageMapper.markAsRead(messageId) > 0;
    }

    public boolean markAllAsRead(Integer userId) {
        return messageMapper.markAllAsRead(userId) > 0;
    }

    public boolean deleteMessage(Integer messageId) {
        return messageMapper.delete(messageId) > 0;
    }
}