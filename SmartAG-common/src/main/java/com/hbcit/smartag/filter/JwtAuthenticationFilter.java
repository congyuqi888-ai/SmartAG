package com.hbcit.smartag.filter;

import com.hbcit.smartag.util.JwtUtil;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * JWT 认证过滤器：在每个请求到达 Controller 前执行，
 * 从请求头取出 token、解析校验签名，并按用户等级授予角色后写入 SecurityContext
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    @Autowired
    private JwtUtil jwtUtil;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String token = request.getHeader("Authorization");   // 从请求头取令牌
        if (token != null && token.startsWith("Bearer ")) {
            token = token.substring(7);                       // 去掉 Bearer 前缀
        }

        if (token != null && !token.isEmpty()) {
            try {
                Claims claims = jwtUtil.parseToken(token);    // 解析并校验签名
                Integer userLevel = claims.get("userLevel", Integer.class);

                // RBAC：等级 1 授予管理员角色
                List<SimpleGrantedAuthority> authorities = new ArrayList<>();
                if (userLevel != null && userLevel == 1) {
                    authorities.add(new SimpleGrantedAuthority("ROLE_ADMIN"));
                }

                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(claims.getSubject(), null, authorities);
                SecurityContextHolder.getContext().setAuthentication(authentication);  // 写入安全上下文
            } catch (Exception ignored) {
                // 令牌无效则不设置认证，由过滤链拦截
            }
        }

        filterChain.doFilter(request, response);
    }
}
