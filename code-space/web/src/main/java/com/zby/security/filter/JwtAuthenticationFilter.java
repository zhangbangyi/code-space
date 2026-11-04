package com.zby.security.filter;

import com.zby.common.utils.JwtUtils;
import com.zby.common.exception.BlogException;
import com.zby.model.pojo.BlogUserDetails;
import com.zby.service.BlogUserDetailsService;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * @author wuyanzhu
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    @Autowired
    private JwtUtils jwtUtils;
    @Autowired
    private BlogUserDetailsService userDetailsService;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getServletPath();
        return "OPTIONS".equals(request.getMethod()) || ("POST".equals(request.getMethod())
                && ("/user/login".equals(path) || "/user/register".equals(path) || "/user/refresh".equals(path)));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain) throws ServletException, IOException {
        String token = request.getHeader("Authorization");
        if (token != null && token.startsWith("Bearer ")) {
            token = token.substring(7);
        }
        if (StringUtils.hasText(token) && !"null".equals(token)) {
            try {
                Claims claims = jwtUtils.parseToken(token);
                String id = claims.get("id", String.class);
                if (StringUtils.hasText(id) && SecurityContextHolder.getContext().getAuthentication() == null) {
                    BlogUserDetails userDetails = userDetailsService.loadUserById(id);
                    UsernamePasswordAuthenticationToken authenticationToken =
                            new UsernamePasswordAuthenticationToken(
                                    userDetails,
                                    null,
                                    userDetails.getAuthorities()
                            );
                    SecurityContextHolder.getContext().setAuthentication(authenticationToken);
                }
            } catch (BlogException | UsernameNotFoundException | NumberFormatException exception) {
                SecurityContextHolder.clearContext();
            } catch (DataAccessException exception) {
                SecurityContextHolder.clearContext();
                response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write("{\"code\":503,\"msg\":\"Authentication service unavailable\"}");
                return;
            }
        }
        chain.doFilter(request, response);
    }
}
