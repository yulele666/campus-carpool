package com.example.campuscarpool.service;

import com.example.campuscarpool.entity.Review;
import com.example.campuscarpool.mapper.ReviewMapper;
import com.example.campuscarpool.mapper.UserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReviewService {

    @Autowired
    private ReviewMapper reviewMapper;

    @Autowired
    private UserMapper userMapper;

    /**
     * 添加评价并更新信誉分
     * @param review 评价对象
     * @return 是否成功
     */
    @Transactional
    public boolean addReview(Review review) {
        // 检查是否已评价过
        int exists = reviewMapper.countByCarpoolAndUsers(
                review.getCarpoolId(),
                review.getFromUserId(),
                review.getToUserId());
        if (exists > 0) {
            System.out.println("已经评价过了");
            return false;
        }

        // 添加评价
        int result = reviewMapper.insert(review);
        if (result > 0) {
            // 更新被评价人的信誉分
            updateCreditScoreByRating(review.getToUserId(), review.getRating());
            return true;
        }
        return false;
    }

    /**
     * 根据评分更新信誉分
     * 好评(4-5星): +2分
     * 中评(3星): 不变
     * 差评(1-2星): -3分
     */
    private void updateCreditScoreByRating(Integer userId, Integer rating) {
        // 获取当前信誉分
        com.example.campuscarpool.entity.User user = userMapper.getById(userId);
        if (user == null) return;

        int currentScore = user.getCreditScore() != null ? user.getCreditScore() : 100;
        int change = 0;

        if (rating >= 4) {
            change = 2;   // 好评 +2
        } else if (rating <= 2) {
            change = -3;  // 差评 -3
        }

        if (change != 0) {
            int newScore = currentScore + change;
            // 信誉分限制在 0-100 之间
            newScore = Math.max(0, Math.min(100, newScore));
            userMapper.updateCreditScore(userId, newScore);
            System.out.println("用户 " + userId + " 信誉分: " + currentScore + " -> " + newScore);
        }
    }

    /**
     * 获取用户收到的评价
     */
    public java.util.List<Review> getReviewsByUserId(Integer userId) {
        return reviewMapper.findByToUserId(userId);
    }

    /**
     * 获取用户的平均评分
     */
    public double getAverageRating(Integer userId) {
        java.util.List<Review> reviews = reviewMapper.findByToUserId(userId);
        if (reviews.isEmpty()) return 0;
        return reviews.stream().mapToInt(Review::getRating).average().orElse(0);
    }
}