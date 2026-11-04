package com.zby.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.zby.model.pojo.Article;
import com.zby.vo.ArticleVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface ArticleMapper extends BaseMapper<Article> {
    int addArticle(Article article);

    /** 公开文章列表：仅已发布，且不含正文 */
    List<ArticleVo> selectArticle();

    int updateArticle(Article article);

    ArticleVo selectArticleContent(Integer id);

    /**
     * 按增量修改互动计数（delta 可为负，SQL 里已做下限 0 保护）
     *
     * 列名固定写在 XML 中，不接受外部传入，避免动态列名注入。
     */
    int updateViewCount(@Param("articleId") Integer articleId, @Param("delta") int delta);

    int updateLikeCount(@Param("articleId") Integer articleId, @Param("delta") int delta);

    int updateCollectCount(@Param("articleId") Integer articleId, @Param("delta") int delta);

    List<ArticleVo> selectPersonalArticle(Integer userId);

    /** 当前用户收藏的文章（仅已发布，按收藏时间倒序） */
    List<ArticleVo> selectMyCollections(@Param("userId") Integer userId);

    /** 个人文章列表：含草稿在内的全部状态，带正文供作者编辑 */
    List<ArticleVo> selectAllPersonalArticle(@Param("userId") Integer userId);

    /**
     * 互动热度榜（公开）：按 view + like*3 + collect*5 倒序，不含正文。
     *
     * @param since 只统计该时间之后发布的文章；传 null 表示不限时间（全站榜）
     */
    List<ArticleVo> selectRankedArticles(@Param("since") LocalDateTime since, @Param("limit") int limit);
}