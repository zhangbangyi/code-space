package com.zby.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.zby.model.pojo.Tags;
import com.zby.vo.TagVo;

import java.util.List;

public interface TagService extends IService<Tags> {
    /**
     * 热门标签（按已发布文章数倒序）
     */
    List<TagVo> selectHotTags(int limit);

    /**
     * 全部标签
     */
    List<TagVo> selectAllTags();

    /**
     * 查询某篇文章的标签名称
     */
    List<String> selectTagNamesByArticleId(Integer articleId);

    /**
     * 覆盖式绑定文章标签：不存在的标签按名称自动建库，多余关联软删除
     *
     * @param articleId 文章ID
     * @param tagNames  标签名称，允许为空（表示清空标签）
     */
    void attachTags(Integer articleId, List<String> tagNames);
}
