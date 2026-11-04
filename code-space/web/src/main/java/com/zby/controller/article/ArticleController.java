package com.zby.controller.article;

import com.zby.common.annotation.OperationLog;
import com.zby.common.utils.ResultUtil;
import com.zby.model.pojo.Article;
import com.zby.model.pojo.BlogUserDetails;
import com.zby.service.ArticleService;
import com.zby.vo.ArticleVo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/article")
@Tag(name = "文章管理")
public class ArticleController {
    /** 榜单单次最多返回条数，与服务端缓存的取样量一致 */
    private static final int MAX_RANK_LIMIT = 20;

    @Autowired
    private ArticleService articleService;

    // 增加文章
    @PostMapping("/addArticle")
    @Operation(summary = "增加文章")
    @OperationLog(title = "文章管理", value = "增加文章", businessType = "ARTICLE")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResultUtil<Integer> addArticle(@RequestBody Article article, Authentication authentication) {
        article.setUserId(((BlogUserDetails) authentication.getPrincipal()).getUserId());
        int article1 = articleService.addArticle(article);
        if (article1 <= 0) {
            return ResultUtil.fail();
        }
        return ResultUtil.success();
    }

    // 查询文章
    @GetMapping("/selectArticle")
    @Operation(summary = "查找文章")
    public ResultUtil<List<ArticleVo>> updateArticle() {
        List<ArticleVo> list = articleService.selectArticle();
        return ResultUtil.success(list);
    }

    // 查询文章内容
    @GetMapping("/selectContent/{id}")
    @Operation(summary = "查找文章内容")
    public ResultUtil<ArticleVo> selectArticleContent(@PathVariable("id") Integer id) {
        ArticleVo article = articleService.selectArticleContent(id);
        return ResultUtil.success(article);
    }

    // 修改文章
    @PutMapping("/updateArticle")
    @Operation(summary = "修改文章")
    @PreAuthorize("""
            @articleSecurityService.canEdit(#article, authentication)
            """)
    public ResultUtil<Integer> updateArticle(@RequestBody Article article) {
        int affectedRows = articleService.updateArticle(article);
        if (affectedRows <= 0) {
            return ResultUtil.fail();
        }
        return ResultUtil.success();
    }

    @DeleteMapping
    @Operation(summary = "删除文章")
    @OperationLog(title = "文章管理", value = "删除文章", businessType = "ARTICLE")
    @PreAuthorize("""
            @articleSecurityService.canDelete(#ids, authentication)
            """)
    public ResultUtil<Object> del(@RequestBody Integer[] ids) {
        int count = articleService.del(List.of(ids));
        return count > 0 ? ResultUtil.success() : ResultUtil.fail();
    }

    // 从认证身份获取当前用户的个人文章
    @Operation(summary = "获取个人文章")
    @GetMapping("/getPersonalArticle")
    public ResultUtil<List<ArticleVo>> getPersonalArticle(Authentication authentication) {
        Integer userId = ((BlogUserDetails) authentication.getPrincipal()).getUserId();
        return articleService.getPersonalArticle(userId);
    }

    /**
     * 当前用户的全部文章（含草稿）
     *
     * 与 getPersonalArticle 的区别：会返回草稿等未公开状态，供创作中心做状态筛选与发布/撤回。
     */
    @Operation(summary = "获取我的全部文章（含草稿）")
    @GetMapping("/getAllPersonalArticle")
    public ResultUtil<List<ArticleVo>> getAllPersonalArticle(Authentication authentication) {
        Integer userId = ((BlogUserDetails) authentication.getPrincipal()).getUserId();
        return articleService.getAllPersonalArticle(userId);
    }

    /**
     * 本周精选：近 7 天互动热度榜（公开，服务端带缓存）
     *
     * limit 夹在 1..MAX_RANK_LIMIT，避免 ?limit=99999 把整表排序结果拖给前端。
     */
    @Operation(summary = "本周精选")
    @GetMapping("/weeklyFeatured")
    public ResultUtil<List<ArticleVo>> weeklyFeatured(@RequestParam(value = "limit", defaultValue = "3") int limit) {
        return ResultUtil.success(articleService.getWeeklyFeatured(clampLimit(limit)));
    }

    /** 推荐阅读：全站互动热度榜（公开，服务端带缓存） */
    @Operation(summary = "推荐阅读")
    @GetMapping("/hotArticles")
    public ResultUtil<List<ArticleVo>> hotArticles(@RequestParam(value = "limit", defaultValue = "3") int limit) {
        return ResultUtil.success(articleService.getHotArticles(clampLimit(limit)));
    }

    private int clampLimit(int limit) {
        return Math.min(Math.max(limit, 1), MAX_RANK_LIMIT);
    }

}
