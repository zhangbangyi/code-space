package com.zby.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.zby.model.pojo.ArticleTags;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ArticleTagsMapper extends BaseMapper<ArticleTags> {
    /**
     * 物理删除某篇文章的全部标签关联。
     * <p>
     * 这里不能用逻辑删除：@TableLogic 会给 UPDATE 的 WHERE 自动追加 deleted = 0，
     * 导致已软删除的旧行永远无法被复用，反复编辑文章会不断堆积 deleted = 1 的残留行。
     * article_tags 是纯关联表，直接物理删除更干净。
     */
    @Delete("delete from article_tags where article_id = #{articleId}")
    int deleteByArticleId(@Param("articleId") Integer articleId);
}
