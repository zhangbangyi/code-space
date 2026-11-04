package com.zby.service.imp;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zby.common.exception.BlogException;
import com.zby.mapper.LikesMapper;
import com.zby.model.enums.MessageTypeEnum;
import com.zby.model.pojo.Article;
import com.zby.model.pojo.Likes;
import com.zby.model.vo.LikeResponse;
import com.zby.service.ArticleService;
import com.zby.service.LikeService;
import com.zby.service.MessageService;
import org.springframework.aop.framework.AopContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LikeServiceImp extends ServiceImpl<LikesMapper, Likes> implements LikeService {
    @Autowired
    private ArticleService articleService;
    @Autowired
    private MessageService messageService;

    @Override
    public LikeResponse toggleLike(Long articleId, Integer userId) {
//        判断文章是否存在
        Article byId = articleService.getById(articleId);
        if (byId == null || byId.getId() == null) {
            throw new BlogException(4101, "文章不存在");
        }
        /**
         * 点赞
         **/
        // 每个用户串行点赞
        // 锁必须要包裹住事务方法
        LikeService postThumbService = (LikeService) AopContext.currentProxy();
        LikeResponse response;
        synchronized (String.valueOf(userId).intern()) {
            response = postThumbService.dotogglelike(userId, byId.getId());
        }
        // 放在事务方法之外：通知不该参与点赞的回滚，点赞失败时也不会留下假消息
        messageService.notifyOnInteraction(byId.getId(), userId, MessageTypeEnum.LIKE, response.isLiked());
        return response;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LikeResponse dotogglelike(Integer userId, Integer articleId) {
        Likes likes = new Likes();
        likes.setUserId(userId);
        likes.setArticleId(articleId);
        //        查询是否已经点赞
        QueryWrapper<Likes> likesQueryWrapper = new QueryWrapper<>();
        likesQueryWrapper.eq("user_id", userId).eq("article_id", articleId);
        Likes toggleLike = this.getOne(likesQueryWrapper);
        boolean liked;
        if (toggleLike != null) {
            // 已点赞 -> 取消
            if (!this.remove(likesQueryWrapper)) {
                throw new BlogException(4101, "取消点赞失败");
            }
            articleService.updateLikeCount(articleId, -1);
            liked = false;
        } else {
            // 未点赞 -> 点赞
            if (!this.save(likes)) {
                throw new BlogException(4102, "点赞失败");
            }
            articleService.updateLikeCount(articleId, 1);
            liked = true;
        }

        /*
         * 总数取数据库实时值：并发下用 ±1 推算会与真实值漂移，
         * 前端因此可以直接采用返回值，无需乐观更新。
         */
        Article updated = articleService.getById(articleId);
        long likeCount = updated == null || updated.getLikeCount() == null ? 0 : updated.getLikeCount();
        return new LikeResponse(liked, likeCount);
    }
}
