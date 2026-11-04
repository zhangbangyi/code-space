package com.zby.service.imp;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zby.common.utils.ResultEnum;
import com.zby.common.exception.BlogException;
import com.zby.mapper.ArticleCollectionMapper;
import com.zby.mapper.ArticleMapper;
import com.zby.mapper.CommentMapper;
import com.zby.mapper.LikesMapper;
import com.zby.model.enums.StatusEnum;
import com.zby.model.pojo.Article;
import com.zby.model.pojo.ArticleCollection;
import com.zby.model.pojo.BlogUserDetails;
import com.zby.model.pojo.Comment;
import com.zby.model.pojo.Likes;
import com.zby.service.ArticleService;
import com.zby.service.TagService;
import com.zby.common.utils.ResultUtil;
import com.zby.vo.ArticleVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.ObjectUtils;

import java.text.MessageFormat;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@Service
public class ArticleServiceImp extends ServiceImpl<ArticleMapper, Article> implements ArticleService {
    /** 榜单一次多取一些再按 limit 切片，避免每个 limit 各占一个缓存键 */
    private static final int RANK_CACHE_SIZE = 20;
    private static final long RANK_CACHE_MINUTES = 10L;
    /** "本周精选"的统计窗口 */
    private static final int FEATURED_WINDOW_DAYS = 7;
    private static final String WEEKLY_FEATURED_CACHE_KEY = "article:featured:weekly";
    private static final String HOT_ARTICLES_CACHE_KEY = "article:hot";

    @Autowired
    private StringRedisTemplate redisTemplate;
    @Autowired
    private ArticleMapper articleMapper;

    @Autowired
    private CommentMapper commentMapper;

    /*
     * 互动状态直接查关联表，而不是注入 LikeService / ArticleCollectionService：
     * 两者都依赖 ArticleService 来改计数，反向注入会形成 Bean 循环。
     */
    @Autowired
    private LikesMapper likesMapper;

    @Autowired
    private ArticleCollectionMapper articleCollectionMapper;

    @Autowired
    private TagService tagService;

    @Override
    public int addArticle(Article article) {
        int count = articleMapper.addArticle(article);
        // 文章落库拿到自增ID后，再同步标签关联
        tagService.attachTags(article.getId(), article.getTagNames());
        return count;
    }

    @Override
    public List<ArticleVo> selectArticle() {
        List<ArticleVo> articles = articleMapper.selectArticle();
        attachUserInteraction(articles);
        return articles;
    }

    @Override
    public int updateArticle(Article article) {
        int affectedRows = articleMapper.updateArticle(article);
        if (affectedRows > 0) {
            // 请求里带了标签才同步，避免局部更新（如仅改标题）时清空已有标签
            if (!ObjectUtils.isEmpty(article.getTagNames())) {
                tagService.attachTags(article.getId(), article.getTagNames());
            }
            // 文章内容带缓存，标签变更后必须失效，否则详情页读到的还是旧标签
            redisTemplate.delete("article:" + article.getId());
            return 1;
        }
        return 0;
    }

    @Override
    public ArticleVo selectArticleContent(Integer id) {
        if (id == null) {
            return null;
        }
        ArticleVo articleVo = loadArticleContent(id);
        if (articleVo == null) {
            return null;
        }

        /*
         * 状态以数据库为准，而不是缓存里的副本。
         *
         * 缓存删除与并发读之间存在竞态：撤回后若恰好有请求用旧的"已发布"副本回填缓存，
         * 已撤回的文章就会继续对匿名访客可见。因此缓存只用于正文，公开性每次实时校验。
         * liveStatus 为 null 说明文章已被删除。
         */
        Article live = getById(id);
        StatusEnum liveStatus = live == null ? null : live.getStatus();
        if (live == null) {
            // 已删除的文章可能还留在正文缓存里，这里一律视为不可访问
            log.warn("拦截已删除文章访问，articleId={}", id);
            return null;
        }
        if (!isPublished(liveStatus) && !isCurrentUser(articleVo.getUserId())) {
            log.warn("拦截未公开文章访问，articleId={}，status={}", id, liveStatus);
            return null;
        }

        /*
         * 互动计数一律以数据库实时值为准：正文缓存 30 分钟，
         * 直接回给前端会让浏览/点赞/收藏停在缓存那一刻。
         * 浏览量本次 +1，所以用实时值加 1，省一次回查。
         */
        articleMapper.updateViewCount(id, 1);
        articleVo.setViewCount(zeroIfNull(live.getViewCount()) + 1);
        articleVo.setLikeCount(zeroIfNull(live.getLikeCount()));
        articleVo.setCollectCount(zeroIfNull(live.getCollectCount()));
        attachUserInteraction(List.of(articleVo));
        return articleVo;
    }

    @Override
    public ResultUtil<List<ArticleVo>> getMyCollections(Integer userId) {
        List<ArticleVo> articles = articleMapper.selectMyCollections(userId);
        // 收藏列表里的每一项必然已收藏，无需再查关联表
        articles.forEach(article -> article.setCollected(true));
        return ResultUtil.success(articles);
    }

    @Override
    public List<ArticleVo> getWeeklyFeatured(int limit) {
        return loadRankedList(WEEKLY_FEATURED_CACHE_KEY, LocalDateTime.now().minusDays(FEATURED_WINDOW_DAYS), limit);
    }

    @Override
    public List<ArticleVo> getHotArticles(int limit) {
        return loadRankedList(HOT_ARTICLES_CACHE_KEY, null, limit);
    }

    /**
     * 读热度榜，命中 Redis 就不查库。
     *
     * 榜单整列表缓存的前提是它只含公开字段：这里刻意不调 attachUserInteraction，
     * liked/collected 属于个人状态，进共用缓存会把 A 的点亮状态漏给 B。
     * 缓存只用于加速、不保证实时，所以读写异常一律吞掉回源，TTL 到点自然刷新。
     */
    private List<ArticleVo> loadRankedList(String cacheKey, LocalDateTime since, int limit) {
        try {
            String cached = redisTemplate.opsForValue().get(cacheKey);
            if (StrUtil.isNotBlank(cached)) {
                return slice(JSONUtil.toList(cached, ArticleVo.class), limit);
            }
        } catch (Exception e) {
            log.warn("读取热度榜缓存失败，回退数据库，cacheKey={}", cacheKey, e);
        }

        List<ArticleVo> articles = articleMapper.selectRankedArticles(since, RANK_CACHE_SIZE);
        try {
            redisTemplate.opsForValue()
                    .set(cacheKey, JSONUtil.toJsonStr(articles), RANK_CACHE_MINUTES, TimeUnit.MINUTES);
        } catch (Exception e) {
            log.warn("写入热度榜缓存失败，不影响本次响应，cacheKey={}", cacheKey, e);
        }
        return slice(articles, limit);
    }

    private List<ArticleVo> slice(List<ArticleVo> articles, int limit) {
        if (articles == null || articles.isEmpty()) {
            return List.of();
        }
        return articles.subList(0, Math.min(Math.max(limit, 1), articles.size()));
    }

    /**
     * 给文章回填当前登录用户的点赞/收藏状态。
     *
     * 匿名访问时不查询，字段保持 null（前端按"未互动"处理）；
     * 这两个字段属于个人状态，绝不能进共用的正文缓存。
     */
    private void attachUserInteraction(List<ArticleVo> articles) {
        Integer userId = currentUserId();
        if (userId == null || articles == null || articles.isEmpty()) {
            return;
        }
        List<Integer> ids = articles.stream()
                .map(ArticleVo::getId)
                .filter(Objects::nonNull)
                .toList();
        if (ids.isEmpty()) {
            return;
        }

        LambdaQueryWrapper<Likes> likedWrapper = new LambdaQueryWrapper<>();
        likedWrapper.select(Likes::getArticleId).eq(Likes::getUserId, userId).in(Likes::getArticleId, ids);
        Set<Integer> likedIds = toArticleIdSet(likesMapper.selectObjs(likedWrapper));

        LambdaQueryWrapper<ArticleCollection> collectedWrapper = new LambdaQueryWrapper<>();
        collectedWrapper.select(ArticleCollection::getArticleId)
                .eq(ArticleCollection::getUserId, userId)
                .in(ArticleCollection::getArticleId, ids);
        Set<Integer> collectedIds = toArticleIdSet(articleCollectionMapper.selectObjs(collectedWrapper));

        articles.forEach(article -> {
            article.setLiked(likedIds.contains(article.getId()));
            article.setCollected(collectedIds.contains(article.getId()));
        });
    }

    private Set<Integer> toArticleIdSet(List<?> rows) {
        return rows.stream()
                .filter(Objects::nonNull)
                .map(obj -> (Integer) obj)
                .collect(Collectors.toSet());
    }

    private int zeroIfNull(Integer value) {
        return value == null ? 0 : value;
    }

    @Override
    public ResultUtil<List<ArticleVo>> getAllPersonalArticle(Integer userId) {
        List<ArticleVo> articles = articleMapper.selectAllPersonalArticle(userId);
        attachUserInteraction(articles);
        return ResultUtil.success(articles);
    }

    /**
     * 取文章正文。
     *
     * 只缓存**已发布**文章：草稿不做缓存，既避免未公开正文落在 Redis 里，
     * 也减少撤回后被旧副本回填的机会。缓存不可用时自动回源。
     */
    private ArticleVo loadArticleContent(Integer id) {
        String key = "article:" + id;
        String cached = null;
        try {
            cached = redisTemplate.opsForValue().get(key);
        } catch (Exception e) {
            log.warn("读取文章缓存失败，回退数据库，articleId={}", id, e);
        }

        if (StrUtil.isNotBlank(cached)) {
            // 缓存只存已发布文章，命中即可直接使用
            return JSONUtil.toBean(cached, ArticleVo.class);
        }

        ArticleVo articleVo = articleMapper.selectArticleContent(id);
        if (articleVo == null) {
            return null;
        }
        articleVo.setTags(tagService.selectTagNamesByArticleId(id));

        if (isPublished(articleVo.getStatus())) {
            try {
                redisTemplate.opsForValue().set(key, JSONUtil.toJsonStr(articleVo), 30, TimeUnit.MINUTES);
            } catch (Exception e) {
                log.warn("写入文章缓存失败，不影响本次响应，articleId={}", id, e);
            }
        }
        return articleVo;
    }

    private boolean isPublished(StatusEnum status) {
        return status == StatusEnum.ARTICLE_STATUS_ENUM_1;
    }

    /** 当前认证用户是否为指定作者；匿名或非本人返回 false */
    private boolean isCurrentUser(Integer authorId) {
        Integer userId = currentUserId();
        return userId != null && authorId != null && authorId.equals(userId);
    }

    /** 当前登录用户 ID；匿名访问返回 null */
    private Integer currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof BlogUserDetails currentUser)) {
            return null;
        }
        return currentUser.getUserId();
    }

    @Transactional(rollbackFor = BlogException.class)
    @Override
    public int del(List<Integer> ids) {
        // 删除文章
        int count = articleMapper.deleteByIds(ids);
        // 删除文章数量不一致抛出异常
        if (count != ids.size()) {
            throw new BlogException(ResultEnum.FAIL.getCode(), MessageFormat.format("有{0}个文章删除失败", ids.size() - count));
        }
        // 构建查询条件
        LambdaQueryWrapper<Comment> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(Comment::getArticleId, ids);
        // 删除评论
        commentMapper.delete(wrapper);
        return count;
    }

    @Override
    public int updateViewCount(Integer articleId, int delta) {
        return articleMapper.updateViewCount(articleId, delta);
    }

    @Override
    public int updateLikeCount(Integer articleId, int delta) {
        return articleMapper.updateLikeCount(articleId, delta);
    }

    @Override
    public int updateCollectCount(Integer articleId, int delta) {
        return articleMapper.updateCollectCount(articleId, delta);
    }

    @Override
    public ResultUtil<List<ArticleVo>> getPersonalArticle(Integer userId) {
        // 根据用户ID查询个人文章
        List<ArticleVo> articleVos = articleMapper.selectPersonalArticle(userId);
        return ResultUtil.success(articleVos);
    }
}
