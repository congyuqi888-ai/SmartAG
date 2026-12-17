package com.hbcit.smartag.util;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * BCrypt 密码工具类：内部使用 BCryptPasswordEncoder。
 * BCrypt 是单向哈希算法，同一密码每次加密结果都不同（内置随机盐），
 * 数据库中只存密文，校验时用 matches() 正向比对，无法反推出原密码
 */
public class BCryptUtil {

    private static final BCryptPasswordEncoder ENCODER = new BCryptPasswordEncoder();

    /** 生成密文（用于初始化/重置数据库密码） */
    public static String encode(String rawPassword) {
        return ENCODER.encode(rawPassword);
    }

    /** 比对明文与库中密文 */
    public static boolean matches(String rawPassword, String encodedPassword) {
        if (rawPassword == null || encodedPassword == null) {
            return false;
        }
        return ENCODER.matches(rawPassword, encodedPassword);
    }
}
