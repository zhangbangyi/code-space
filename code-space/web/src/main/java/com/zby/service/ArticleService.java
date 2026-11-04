package com.zby.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.zby.common.utils.ResultUtil;
import com.zby.model.pojo.Article;
import com.zby.vo.ArticleVo;

import java.util.List;

public interface ArticleService extends IService<Article> {
    int addArticle(Article article);

    List<ArticleVo> selectArticle();

    int updateArticle(Article article);

    ArticleVo selectArticleContent(Integer id);

    int del(List<Integer> ids);

    /**
     * 按增量修改互动计数（delta 传 ±1，SQL 侧已限制不小于 0）
     *
     * 三个方法只碰各自的列：点赞不能写到浏览数列上。
     */
    int updateViewCount(Integer articleId, int delta);

    int updateLikeCount(Integer articleId, int delta);

    int updateCollectCount(Integer articleId, int delta);

    ResultUtil<List<ArticleVo>> getPersonalArticle(Integer userId);

    /** 本人全部文章（含草稿），供创作中心管理 */
    ResultUtil<List<ArticleVo>> getAllPersonalArticle(Integer userId);

    /** 当前用户收藏的文章列表 */
    ResultUtil<List<ArticleVo>> getMyCollections(Integer userId);

    /**
     * 近 7 天互动热度榜，供首页"本周精选"。
     *
     * 公开数据且带 Redis 缓存，因此不含 liked/collected 这类当前用户状态。
     */
    List<ArticleVo> getWeeklyFeatured(int limit);

    /** 全站互动热度榜，供首页"推荐阅读" */
    List<ArticleVo> getHotArticles(int limit);

}
