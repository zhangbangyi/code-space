package com.zby.service.imp;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zby.mapper.ArticleTagsMapper;
import com.zby.model.pojo.ArticleTags;
import com.zby.service.ArticleTagsService;
import org.springframework.stereotype.Service;

@Service
public class ArticleTagsServiceImp extends ServiceImpl<ArticleTagsMapper, ArticleTags> implements ArticleTagsService {
}
