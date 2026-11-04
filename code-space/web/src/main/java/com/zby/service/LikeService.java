package com.zby.service;


import com.baomidou.mybatisplus.extension.service.IService;
import com.zby.model.pojo.Likes;
import com.zby.model.vo.LikeResponse;

public interface LikeService extends IService<Likes> {
    /**
     * 点赞 / 取消点赞，返回操作后的真实状态与总数
     */
    LikeResponse toggleLike(Long articleId, Integer userId);

    /**
     * 文章点赞（内部服务）
     *
     * 必须经 AopContext.currentProxy() 调用，否则 @Transactional 不生效。
     */
    LikeResponse dotogglelike(Integer userId, Integer articleId);
}
