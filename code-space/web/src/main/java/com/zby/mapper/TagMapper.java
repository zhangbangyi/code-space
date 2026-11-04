package com.zby.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.zby.model.pojo.Tags;
import com.zby.vo.TagVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface TagMapper extends BaseMapper<Tags> {
    /**
     * 按已发布文章数倒序查询热门标签
     *
     * @param limit 返回条数
     * @return 标签及其文章数
     */
    List<TagVo> selectHotTags(@Param("limit") int limit);

    /**
     * 查询全部标签（按名称排序）
     */
    List<TagVo> selectAllTags();

    /**
     * 查询某篇文章的标签名称
     */
    List<String> selectTagNamesByArticleId(@Param("articleId") Integer articleId);
}
