package com.zby.service.imp;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zby.common.exception.BlogException;
import com.zby.mapper.ArticleCollectionMapper;
import com.zby.model.enums.MessageTypeEnum;
import com.zby.model.pojo.Article;
import com.zby.model.pojo.ArticleCollection;
import com.zby.model.vo.CollectResponse;
import com.zby.service.ArticleCollectionService;
import com.zby.service.ArticleService;
import com.zby.service.MessageService;
import org.springframework.aop.framework.AopContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ArticleCollectionServiceImp extends ServiceImpl<ArticleCollectionMapper, ArticleCollection>
        implements ArticleCollectionService {

    @Autowired
    private ArticleService articleService;
    @Autowired
    private MessageService messageService;

    @Override
    public CollectResponse toggleCollect(Long articleId, Integer userId) {
        ArticleCollection record = new ArticleCollection();
        record.setUserId(userId);
        record.setArticleId(requireArticleId(articleId));
        // 与点赞一致：同一用户的收藏串行执行，避免并发下收藏数与关联表错位
        ArticleCollectionService proxy = (ArticleCollectionService) AopContext.currentProxy();
        CollectResponse response;
        synchronized (String.valueOf(userId).intern()) {
            response = proxy.doToggleCollect(record);
        }
        // 与点赞同理：收藏事务提交之后再通知
        messageService.notifyOnInteraction(record.getArticleId(), userId, MessageTypeEnum.COLLECT,
                response.isCollected());
        return response;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CollectResponse doToggleCollect(ArticleCollection record) {
        QueryWrapper<ArticleCollection> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", record.getUserId()).eq("article_id", record.getArticleId());
        ArticleCollection exists = this.getOne(wrapper, false);
        boolean collected;
        if (exists != null) {
            if (!this.remove(wrapper)) {
                throw new BlogException(4103, "取消收藏失败");
            }
            articleService.updateCollectCount(record.getArticleId(), -1);
            collected = false;
        } else {
            if (!this.save(record)) {
                throw new BlogException(4104, "收藏失败");
            }
            articleService.updateCollectCount(record.getArticleId(), 1);
            collected = true;
        }
        return new CollectResponse(collected, latestCollectCount(record.getArticleId()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CollectResponse cancelCollect(Long articleId, Integer userId) {
        Integer id = requireArticleId(articleId);
        QueryWrapper<ArticleCollection> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId).eq("article_id", id);
        // 未收藏时 remove 返回 false，直接跳过减计数，保证取消操作幂等
        if (this.remove(wrapper)) {
            articleService.updateCollectCount(id, -1);
        }
        CollectResponse response = new CollectResponse(false, latestCollectCount(id));
        messageService.notifyOnInteraction(id, userId, MessageTypeEnum.COLLECT, response.isCollected());
        return response;
    }

    /** 校验文章存在并返回其主键 */
    private Integer requireArticleId(Long articleId) {
        if (articleId == null || articleId <= 0) {
            throw new BlogException(4000, "文章ID必须大于0");
        }
        Article article = articleService.getById(articleId);
        if (article == null || article.getId() == null) {
            throw new BlogException(4101, "文章不存在");
        }
        return article.getId();
    }

    /**
     * 取操作后的收藏总数。
     *
     * 计数以数据库为准而不是 ±1 推算：并发下推算值会与真实值漂移，
     * 前端拿到真实值后无需再做乐观更新。
     */
    private Integer latestCollectCount(Integer articleId) {
        Article article = articleService.getById(articleId);
        if (article == null || article.getCollectCount() == null) {
            return 0;
        }
        return article.getCollectCount();
    }
}
