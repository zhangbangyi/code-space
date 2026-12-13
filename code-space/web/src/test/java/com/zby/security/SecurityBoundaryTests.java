package com.zby.security;

import com.zby.common.exception.BlogException;
import com.zby.common.exception.GlobalExceptionHandler;
import com.zby.common.utils.JwtUtils;
import com.zby.config.SecurityConfig;
import com.zby.controller.article.ArticleCollectionController;
import com.zby.controller.article.ArticleController;
import com.zby.controller.article.ArticleLikesController;
import com.zby.controller.article.CommentController;
import com.zby.controller.article.ContentBlocksController;
import com.zby.controller.category.CategoryController;
import com.zby.controller.user.MessageController;
import com.zby.controller.user.UserInfoController;
import com.zby.model.enums.RoleEnum;
import com.zby.model.pojo.Article;
import com.zby.model.pojo.BlogUserDetails;
import com.zby.model.pojo.Comment;
import com.zby.monitor.CacheController;
import com.zby.security.filter.JwtAuthenticationFilter;
import com.zby.service.ArticleCollectionService;
import com.zby.service.CategoryService;
import com.zby.service.ArticleSecurityService;
import com.zby.service.ArticleService;
import com.zby.service.BlogUserDetailsService;
import com.zby.service.ContentBlocksService;
import com.zby.service.MessageService;
import com.zby.service.UserInfoService;
import com.zby.vo.UserInfoVo;
import com.zby.service.LikeService;
import com.zby.service.imp.CommentServiceImp;
import com.google.common.util.concurrent.RateLimiter;
import io.jsonwebtoken.Jwts;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.jdbc.CannotGetJdbcConnectionException;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {ArticleController.class, ArticleLikesController.class,
        ArticleCollectionController.class,
        CommentController.class, ContentBlocksController.class, CategoryController.class, UserInfoController.class,
        MessageController.class, CacheController.class})
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, ArticleSecurityService.class,
        GlobalExceptionHandler.class})
@ContextConfiguration(classes = SecurityBoundaryTests.TestApplication.class)
class SecurityBoundaryTests {
    @Configuration(proxyBeanMethods = false)
    @Import({ArticleController.class, ArticleLikesController.class, ArticleCollectionController.class,
            CommentController.class, ContentBlocksController.class, CategoryController.class, UserInfoController.class,
            MessageController.class, CacheController.class})
    static class TestApplication {
    }

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private JwtUtils jwtUtils;
    @MockitoBean
    private BlogUserDetailsService userDetailsService;
    @MockitoBean
    private ArticleService articleService;
    @MockitoBean
    private CategoryService categoryService;
    @MockitoBean
    private LikeService likeService;
    @MockitoBean
    private ArticleCollectionService articleCollectionService;
    @MockitoBean
    private CommentServiceImp commentService;
    @MockitoBean
    private MessageService messageService;
    @MockitoBean
    private ContentBlocksService contentBlocksService;
    @MockitoBean
    private UserInfoService userInfoService;
    @MockitoBean(name = "likeRateLimiter")
    private RateLimiter rateLimiter;
    @MockitoBean(name = "collectRateLimiter")
    private RateLimiter collectRateLimiter;
    @MockitoBean
    private RedisTemplate<String, String> redisTemplate;

    @BeforeEach
    void prepareUsers() {
        for (String id : List.of("1", "2", "3")) {
            when(jwtUtils.parseToken("token-" + id)).thenReturn(Jwts.claims().add("id", id).build());
            when(userDetailsService.loadUserById(id)).thenReturn(new BlogUserDetails(
                    Integer.valueOf(id), "user-" + id, null, "3".equals(id) ? RoleEnum.ADMIN : RoleEnum.USER));
        }
        Article article = new Article();
        article.setId(10);
        article.setUserId(1);
        when(articleService.getById(10L)).thenReturn(article);
        when(articleService.updateArticle(any())).thenReturn(1);
        when(articleService.del(any())).thenReturn(1);
        when(rateLimiter.tryAcquire()).thenReturn(true);
        when(collectRateLimiter.tryAcquire()).thenReturn(true);
    }

    @Test
    void anonymousReadersCanReadArticlesAndComments() throws Exception {
        mvc.perform(get("/article/selectArticle")).andExpect(status().isOk());
        mvc.perform(get("/comment/selectComment").param("id", "10")).andExpect(status().isOk());
        mvc.perform(get("/category/list")).andExpect(status().isOk());
    }

    /**
     * 榜单接口必须匿名可访问，且 limit 由服务端夹取。
     *
     * 白名单漏配会直接 403，首页两张卡片就集体降级；limit 不夹取则 ?limit=99999
     * 能把整表排序结果拖给前端。
     */
    @Test
    void rankingEndpointsArePublicAndClampTheirLimit() throws Exception {
        mvc.perform(get("/article/weeklyFeatured")).andExpect(status().isOk());
        mvc.perform(get("/article/hotArticles").param("limit", "99999")).andExpect(status().isOk());
        mvc.perform(get("/article/hotArticles").param("limit", "0")).andExpect(status().isOk());

        verify(articleService).getWeeklyFeatured(3);
        verify(articleService).getHotArticles(20);
        verify(articleService).getHotArticles(1);
    }

    @Test
    void anonymousWritersAndMonitoringAreRejected() throws Exception {
        mvc.perform(post("/article/addArticle").contentType("application/json").content("{}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/monitor/cache")).andExpect(status().isUnauthorized());
        mvc.perform(get("/article/getPersonalArticle")).andExpect(status().isUnauthorized());
        verifyNoInteractions(articleService, redisTemplate);
    }

    @Test
    void onlyAdminMayAccessMonitoring() throws Exception {
        mvc.perform(get("/monitor/cache").header("Authorization", "token-1"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(redisTemplate);
    }

    @Test
    void ownerMayUpdateAndNonOwnerReceivesRealForbiddenStatus() throws Exception {
        mvc.perform(put("/article/updateArticle").header("Authorization", "Bearer token-1")
                        .contentType("application/json").content("{\"id\":10,\"title\":\"updated\"}"))
                .andExpect(status().isOk());
        mvc.perform(put("/article/updateArticle").header("Authorization", "token-2")
                        .contentType("application/json").content("{\"id\":10}"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(403));
        verify(articleService, times(1)).updateArticle(any());
    }

    @Test
    void adminMayUpdateOthersArticles() throws Exception {
        mvc.perform(put("/article/updateArticle").header("Authorization", "token-3")
                        .contentType("application/json").content("{\"id\":10}"))
                .andExpect(status().isOk());
    }

    @Test
    void mixedOwnershipBatchCannotBeDeleted() throws Exception {
        Article otherArticle = new Article();
        otherArticle.setId(11);
        otherArticle.setUserId(2);
        when(articleService.getById(11L)).thenReturn(otherArticle);
        mvc.perform(delete("/article").header("Authorization", "token-1")
                        .contentType("application/json").content("[10,11]"))
                .andExpect(status().isForbidden());
        verify(articleService, never()).del(any());
    }

    @Test
    void ownerMayDeleteAndAdminCannotSubmitEmptyBatch() throws Exception {
        mvc.perform(delete("/article").header("Authorization", "token-1")
                        .contentType("application/json").content("[10]"))
                .andExpect(status().isOk());
        mvc.perform(delete("/article").header("Authorization", "token-3")
                        .contentType("application/json").content("[]"))
                .andExpect(status().isForbidden());
        verify(articleService, times(1)).del(any());
    }

    @Test
    void identityCannotBeForgedInPublicationCommentsOrLikes() throws Exception {
        mvc.perform(post("/article/addArticle").header("Authorization", "token-1")
                        .contentType("application/json").content("{\"userId\":99}"))
                .andExpect(status().isOk());
        verify(articleService).addArticle(argThat(article -> article.getUserId() == 1));
        mvc.perform(post("/comment/insertComment").header("Authorization", "token-1")
                        .contentType("application/json").content("{\"userId\":99,\"articleId\":10,\"content\":\"test\"}"))
                .andExpect(status().isOk());
        verify(commentService).inertComment(argThat(comment -> comment.getUserId() == 1));
        mvc.perform(post("/likes/toggle").header("Authorization", "token-1")
                        .param("articleId", "10").param("id", "99"))
                .andExpect(status().isOk());
        verify(likeService).toggleLike(10L, 1);
    }

    /**
     * 收藏的三个入口都必须以认证身份为准：
     * 请求参数里的 userId 一律忽略，否则可以替别人增删收藏。
     */
    @Test
    void collectionWritesUseAuthenticatedIdentityAndRejectAnonymous() throws Exception {
        mvc.perform(post("/collection/toggle").header("Authorization", "token-2")
                        .param("articleId", "10").param("userId", "99"))
                .andExpect(status().isOk());
        verify(articleCollectionService).toggleCollect(10L, 2);

        mvc.perform(delete("/collection").header("Authorization", "token-1")
                        .param("articleId", "10"))
                .andExpect(status().isOk());
        verify(articleCollectionService).cancelCollect(10L, 1);

        mvc.perform(get("/collection/selectMyCollection").header("Authorization", "token-1"))
                .andExpect(status().isOk());
        verify(articleService).getMyCollections(1);

        mvc.perform(post("/collection/toggle").param("articleId", "10"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/collection/selectMyCollection"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void personalArticlesIgnoreLegacyQueryToken() throws Exception {        mvc.perform(get("/article/getPersonalArticle").header("Authorization", "token-1")
                        .param("token", "token-2"))
                .andExpect(status().isOk());
        verify(articleService).getPersonalArticle(1);
    }

    @Test
    void onlyOwnerOrAdminMayInsertContentBlocks() throws Exception {
        mvc.perform(post("/article/insertContent").header("Authorization", "token-1")
                        .contentType("application/json").content("{\"articleId\":10}"))
                .andExpect(status().isOk());
        mvc.perform(post("/article/insertContent").header("Authorization", "token-2")
                        .contentType("application/json").content("{\"articleId\":10}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/article/insertContent").header("Authorization", "token-3")
                        .contentType("application/json").content("{\"articleId\":10}"))
                .andExpect(status().isOk());
        verify(contentBlocksService, times(2)).insertContentBlocks(any());
    }

    @Test
    void invalidTokenAndUnavailableDatabaseAreDistinct() throws Exception {
        when(jwtUtils.parseToken("invalid")).thenThrow(new BlogException(401, "invalid"));
        mvc.perform(get("/userInfo/selectUserInfo").header("Authorization", "invalid"))
                .andExpect(status().isUnauthorized());
        when(userDetailsService.loadUserById("1"))
                .thenThrow(new CannotGetJdbcConnectionException("offline"));
        mvc.perform(get("/monitor/cache").header("Authorization", "token-1"))
                .andExpect(status().isServiceUnavailable());
    }

    @Test
    void personalProfileCrudRequiresAuthentication() throws Exception {
        UserInfoVo profile = new UserInfoVo();
        profile.setUserId(1);
        profile.setAuthorName("user-1");
        when(userInfoService.selectUserInfo()).thenReturn(profile);

        mvc.perform(get("/userInfo/selectUserInfo"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/userInfo/selectUserInfo").header("Authorization", "token-1"))
                .andExpect(status().isOk());
        mvc.perform(post("/userInfo/updateUserInfo").header("Authorization", "token-1")
                        .contentType("application/json").content("{\"userId\":99,\"authorName\":\"updated\"}"))
                .andExpect(status().isOk());
        mvc.perform(delete("/userInfo/deleteUserInfo").header("Authorization", "token-1"))
                .andExpect(status().isOk());
        verify(userInfoService).updateUserInfo(argThat(value -> value.getUserId() == 99));
        verify(userInfoService).clearUserInfo();
    }

    /**
     * 消息接口一律以登录身份取人：控制器不提供 userId 入参，
     * 所以只要它把认证主体交给 Service 就不存在越权读取的入口。
     */
    @Test
    void messageEndpointsUseAuthenticatedIdentityAndRejectAnonymous() throws Exception {
        mvc.perform(get("/message/list")).andExpect(status().isUnauthorized());
        mvc.perform(get("/message/unreadCount")).andExpect(status().isUnauthorized());
        mvc.perform(delete("/message")).andExpect(status().isUnauthorized());

        mvc.perform(get("/message/list").header("Authorization", "token-2").param("limit", "99999"))
                .andExpect(status().isOk());
        verify(messageService).getMyMessages(2, false, 200);

        mvc.perform(put("/message/read/5").header("Authorization", "token-1"))
                .andExpect(status().isOk());
        verify(messageService).markRead(1, 5, true);

        mvc.perform(put("/message/readAll").header("Authorization", "token-1"))
                .andExpect(status().isOk());
        verify(messageService).markAllRead(1);

        mvc.perform(delete("/message/5").header("Authorization", "token-1"))
                .andExpect(status().isOk());
        verify(messageService).deleteMessage(1, 5);

        mvc.perform(delete("/message").header("Authorization", "token-1"))
                .andExpect(status().isOk());
        verify(messageService).clearMessages(1);
    }

    @Test
    void onlyAdminMaySendSystemMessages() throws Exception {
        mvc.perform(post("/message/system").header("Authorization", "token-2")
                        .contentType("application/json").content("{\"title\":\"维护通知\",\"content\":\"今晚停机\"}"))
                .andExpect(status().isForbidden());

        mvc.perform(post("/message/system").header("Authorization", "token-3")
                        .contentType("application/json").content("{\"title\":\"维护通知\",\"content\":\"今晚停机\"}"))
                .andExpect(status().isOk());
        verify(messageService).sendSystemMessage(null, "维护通知", "今晚停机");

        mvc.perform(post("/message/system").contentType("application/json").content("{\"title\":\"x\"}"))
                .andExpect(status().isUnauthorized());
    }
}
