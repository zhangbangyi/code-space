package com.zby.controller.article;

import com.google.common.util.concurrent.RateLimiter;
import com.zby.common.exception.BlogException;
import com.zby.common.utils.ResultUtil;
import com.zby.model.pojo.BlogUserDetails;
import com.zby.model.vo.CollectResponse;
import com.zby.service.ArticleCollectionService;
import com.zby.service.ArticleService;
import com.zby.vo.ArticleVo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping(value = "/collection")
@Tag(name = "文章收藏管理")
public class ArticleCollectionController {
    @Resource
    @Qualifier("collectRateLimiter")
    private RateLimiter collectRateLimiter;
    @Resource
    private ArticleCollectionService articleCollectionService;
    @Resource
    private ArticleService articleService;

    /**
     * 收藏 / 取消收藏
     */
    @PostMapping("/toggle")
    @Operation(summary = "收藏或取消收藏文章")
    public ResultUtil<CollectResponse> toggleCollect(@RequestParam Long articleId, Authentication authentication) {
        Integer userId = currentUserId(authentication);
        if (!collectRateLimiter.tryAcquire()) {
            throw new BlogException(429, "操作过于频繁，请稍后再试");
        }
        return ResultUtil.success(articleCollectionService.toggleCollect(articleId, userId));
    }

    /**
     * 取消收藏（收藏列表页用，未收藏时幂等返回）
     */
    @DeleteMapping
    @Operation(summary = "取消收藏文章")
    public ResultUtil<CollectResponse> cancelCollect(@RequestParam Long articleId, Authentication authentication) {
        Integer userId = currentUserId(authentication);
        if (articleId == null || articleId <= 0) {
            throw new BlogException(4000, "文章ID必须大于0");
        }
        return ResultUtil.success(articleCollectionService.cancelCollect(articleId, userId));
    }

    /**
     * 我的收藏列表
     */
    @GetMapping("/selectMyCollection")
    @Operation(summary = "查询我的收藏")
    public ResultUtil<List<ArticleVo>> selectMyCollection(Authentication authentication) {
        return articleService.getMyCollections(currentUserId(authentication));
    }

    /**
     * 用户身份只认认证主体，不接受请求参数里的 userId，
     * 否则任何人都能替别人收藏/取消收藏。
     */
    private Integer currentUserId(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof BlogUserDetails userDetails)) {
            throw new BlogException(401, "请先登录");
        }
        return userDetails.getUserId();
    }
}
