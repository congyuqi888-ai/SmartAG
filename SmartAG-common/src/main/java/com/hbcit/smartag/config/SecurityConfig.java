package com.hbcit.smartag.config;

import com.hbcit.smartag.filter.JwtAuthenticationFilter;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.io.IOException;

/**
 * SecurityFilterChain 安全过滤链配置：
 * JWT 无状态认证，登录接口放行，其余接口按角色授权
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Autowired
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    /** BCrypt 密码编码器（BCrypt 内置随机盐，同一密码每次密文不同） */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // 前后端分离走 JWT，不需要 CSRF 防护与会话
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // 登录接口放行
                        .requestMatchers("/api/user/login").permitAll()
                        // 传感器数据上报接口放行（模拟器无 token，必须放行否则 403）
                        .requestMatchers("/sensor/insert").permitAll()
                        // 告警查询接口放行（前端演示页无 token）
                        .requestMatchers("/alert/**").permitAll()
                        // 上传后的图片静态访问放行：浏览器 <img src> 不会带 token，
                        // 不放行的话农事记录里的现场照片会全部 403
                        .requestMatchers("/uploads/**").permitAll()
                        // 管理接口：需要 ROLE_ADMIN（由用户等级 user_level=1 授予），用于验证 403
                        .requestMatchers("/test/**").hasRole("ADMIN")
                        // 其余接口一律需要登录，用于验证 401
                        .anyRequest().authenticated()
                )
                .exceptionHandling(ex -> ex
                        // 未登录/令牌无效 → 401
                        .authenticationEntryPoint((request, response, e) ->
                                writeJson(response, HttpServletResponse.SC_UNAUTHORIZED, "未登录或令牌无效"))
                        // 已登录但权限不足 → 403
                        .accessDeniedHandler((request, response, e) ->
                                writeJson(response, HttpServletResponse.SC_FORBIDDEN, "权限不足"))
                )
                // JWT 过滤器插在用户名密码认证过滤器之前
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    /**
     * 直接写回响应体。
     * 这里刻意不用 response.sendError()：sendError 会触发容器向 /error 的内部转发，
     * 该转发会再次经过安全过滤链，把 403 覆盖成 401，导致「未登录」和「权限不足」无法区分。
     */
    private static void writeJson(HttpServletResponse response, int status, String msg) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":0,\"msg\":\"" + msg + "\",\"data\":null}");
    }
}
