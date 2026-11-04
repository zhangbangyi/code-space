package com.zby.service.imp;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zby.mapper.ArticleTagsMapper;
import com.zby.mapper.TagMapper;
import com.zby.model.pojo.ArticleTags;
import com.zby.model.pojo.Tags;
import com.zby.service.ArticleTagsService;
import com.zby.service.TagService;
import com.zby.vo.TagVo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

@Service
public class TagServiceImp extends ServiceImpl<TagMapper, Tags> implements TagService {
    private static final int MAX_ARTICLE_TAGS = 10;
    private static final int MAX_TAG_NAME_LENGTH = 50;

    @Autowired
    private TagMapper tagMapper;

    @Autowired
    private ArticleTagsMapper articleTagsMapper;

    @Autowired
    private ArticleTagsService articleTagsService;

    @Override
    public List<TagVo> selectHotTags(int limit) {
        return tagMapper.selectHotTags(Math.max(limit, 1));
    }

    @Override
    public List<TagVo> selectAllTags() {
        return tagMapper.selectAllTags();
    }

    @Override
    public List<String> selectTagNamesByArticleId(Integer articleId) {
        return articleId == null ? List.of() : tagMapper.selectTagNamesByArticleId(articleId);
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void attachTags(Integer articleId, List<String> tagNames) {
        if (articleId == null) {
            return;
        }
        List<Integer> tagIds = new ArrayList<>();
        // 去重后逐个取用或建档，避免同一标签被关联多次
        for (String name : normalize(tagNames)) {
            tagIds.add(findOrCreateTag(name));
        }

        // 覆盖式更新：直接物理清空该文章的旧关联再重建，表里不会留下 deleted = 1 的残留
        articleTagsMapper.deleteByArticleId(articleId);

        for (Integer tagId : tagIds) {
            ArticleTags articleTags = new ArticleTags();
            articleTags.setArticleId(articleId);
            articleTags.setTagId(tagId);
            articleTagsService.save(articleTags);
        }
    }

    private List<String> normalize(List<String> tagNames) {
        if (tagNames == null || tagNames.isEmpty()) {
            return List.of();
        }
        LinkedHashSet<String> unique = new LinkedHashSet<>();
        for (String name : tagNames) {
            if (name == null) {
                continue;
            }
            String trimmed = name.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            unique.add(trimmed.length() > MAX_TAG_NAME_LENGTH
                    ? trimmed.substring(0, MAX_TAG_NAME_LENGTH)
                    : trimmed);
            if (unique.size() >= MAX_ARTICLE_TAGS) {
                break;
            }
        }
        return List.copyOf(unique);
    }

    private Integer findOrCreateTag(String name) {
        Tags existing = findByName(name);
        if (existing != null) {
            return existing.getId();
        }
        Tags tag = new Tags();
        tag.setName(name);
        try {
            save(tag);
            return tag.getId();
        } catch (DuplicateKeyException e) {
            // tags.name 上有唯一索引：并发发布同一新标签时会撞车，回查即可
            Tags created = findByName(name);
            if (created == null) {
                throw e;
            }
            return created.getId();
        }
    }

    private Tags findByName(String name) {
        return getOne(new LambdaQueryWrapper<Tags>()
                .eq(Tags::getName, name)
                .last("limit 1"));
    }
}
