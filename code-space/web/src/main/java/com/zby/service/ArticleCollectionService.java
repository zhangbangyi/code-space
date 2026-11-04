package com.zby.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.zby.model.pojo.ArticleCollection;
import com.zby.model.vo.CollectResponse;

public interface ArticleCollectionService extends IService<ArticleCollection> {

    /** 收藏 / 取消收藏（同一篇文章按当前状态取反） */
    CollectResponse toggleCollect(Long articleId, Integer userId);

    /**
     * 收藏状态落库的内部方法
     *
     * 必须经 AopContext.currentProxy() 调用，否则 @Transactional 不生效——
     * 与 LikeService.dotogglelike 同一套约束。
     */
    CollectResponse doToggleCollect(ArticleCollection record);

    /** 取消收藏；未收藏时幂等返回，不会把收藏数减成负数 */
    CollectResponse cancelCollect(Long articleId, Integer userId);
}
