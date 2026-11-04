package com.zby.controller.article;

import com.google.common.util.concurrent.RateLimiter;
import com.zby.common.exception.BlogException;
import com.zby.common.utils.ResultUtil;
import com.zby.model.pojo.BlogUserDetails;
import com.zby.model.vo.LikeResponse;
import com.zby.service.LikeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(value = "/likes")
@Tag(name = "文章点赞管理")
public class ArticleLikesController {
    @Resource
    @Qualifier("likeRateLimiter")
    // 注入限流器
    private RateLimiter likeRateLimiter;
    @Resource
    private LikeService likeService;

    /**
     * 点赞和取消功能
     */
    @PostMapping("/toggle")
    @Operation(summary = "文章点赞")
    public ResultUtil<LikeResponse> toggleLike(@RequestParam Long articleId, Authentication authentication) {
        if (articleId == null || articleId <= 0) {
            throw new BlogException(4000, "文章ID必须大于0");
        }
        Integer userId = ((BlogUserDetails) authentication.getPrincipal()).getUserId();
        // 限流控制 (每秒最多5次操作)
        if (!likeRateLimiter.tryAcquire()) {
            throw new BlogException(429, "操作过于频繁，请稍后再试");
        }
        LikeResponse result = likeService.toggleLike(articleId, userId);

        return ResultUtil.success(result);
    }
}
