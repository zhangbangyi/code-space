package com.zby.service;

import com.zby.model.pojo.Article;
import com.zby.model.pojo.BlogUserDetails;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import java.util.Arrays;

@Service("articleSecurityService")
public class ArticleSecurityService {

    @Autowired
    private ArticleService articleService;

    /**
     * 判断当前用户是否是文章作者
     */
    public boolean isOwner(Long articleId, Authentication authentication) {
        Integer currentUserId = currentUserId(authentication);
        if (currentUserId == null || articleId == null || articleId <= 0) {
            return false;
        }
        Article article = articleService.getById(articleId);
        return article != null && currentUserId.equals(article.getUserId());
    }

    public boolean canEdit(Article article, Authentication authentication) {
        return article != null && article.getId() != null && article.getId() > 0
                && (isAdmin(authentication) || isOwner(article.getId().longValue(), authentication));
    }

    public boolean canDelete(Integer[] ids, Authentication authentication) {
        if (ids == null || ids.length == 0 || Arrays.stream(ids).anyMatch(id -> id == null || id <= 0)
                || Arrays.stream(ids).distinct().count() != ids.length) {
            return false;
        }
        if (isAdmin(authentication)) {
            return true;
        }
        for (Integer id : ids) {
            if (id == null || !isOwner(id.longValue(), authentication)) {
                return false;
            }
        }
        return true;
    }

    /**
     * 判断当前用户是否是管理员
     */
    public boolean isAdmin(Authentication authentication) {
        return authentication != null && authentication.isAuthenticated() && authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
    }

    private Integer currentUserId(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof BlogUserDetails userDetails)) {
            return null;
        }
        return userDetails.getUserId();
    }
}
