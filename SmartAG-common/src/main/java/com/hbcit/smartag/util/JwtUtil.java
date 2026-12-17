package com.hbcit.smartag.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * JWT 工具类：@ConfigurationProperties 将 yml 中 jwt.* 自动绑定到本类字段，
 * 实现配置外置化 —— 改密钥、过期时间只动配置文件，不动代码
 */
@Component
@ConfigurationProperties(prefix = "jwt")
@Data
public class JwtUtil {

    /** 签名密钥 */
    private String secret;

    /** 过期时间（秒） */
    private long expiration;

    /** 由密钥生成 HMAC 签名用的 Key */
    private SecretKey key() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 签发令牌：内部自动封装用户信息并签名，无需手动构造 claims
     */
    public String generateToken(String userId, String userName, Integer userLevel) {
        Date now = new Date();
        Date expireAt = new Date(now.getTime() + expiration * 1000);
        return Jwts.builder()
                .subject(userId)
                .claim("userId", userId)
                .claim("userName", userName)
                .claim("userLevel", userLevel)
                .issuedAt(now)
                .expiration(expireAt)
                .signWith(key())
                .compact();
    }

    /**
     * 解析令牌并校验签名，签名不合法或已过期会抛出异常
     */
    public Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(key())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
