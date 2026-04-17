package com.example.campuscarpool.service;

import com.example.campuscarpool.entity.Favorite;
import com.example.campuscarpool.mapper.FavoriteMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class FavoriteService {

    @Autowired
    private FavoriteMapper favoriteMapper;

    // 添加收藏
    @Transactional
    public boolean addFavorite(Integer userId, Integer carpoolId) {
        // 检查是否已收藏
        if (favoriteMapper.isFavorited(userId, carpoolId) > 0) {
            return false;
        }
        Favorite favorite = new Favorite();
        favorite.setUserId(userId);
        favorite.setCarpoolId(carpoolId);
        return favoriteMapper.insert(favorite) > 0;
    }

    // 取消收藏
    @Transactional
    public boolean removeFavorite(Integer userId, Integer carpoolId) {
        return favoriteMapper.delete(userId, carpoolId) > 0;
    }

    // 检查是否已收藏
    public boolean isFavorited(Integer userId, Integer carpoolId) {
        return favoriteMapper.isFavorited(userId, carpoolId) > 0;
    }

    // 获取用户收藏的拼车ID列表
    public List<Integer> getFavoriteCarpoolIds(Integer userId) {
        return favoriteMapper.findFavoriteCarpoolIds(userId);
    }
}