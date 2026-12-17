package com.hbcit.smartag.config;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/**
 * 时间格式兼容配置。
 * <p>
 * 问题背景：传感器模拟器上报的 collectionTime 可能是「2026-10-21 21:12:00」（空格分隔），
 * 也可能是「2026-10-21T21:12:00」（ISO-8601）。Jackson 默认只认后者，
 * 用空格格式会抛 DateTimeParseException，接口直接 500。
 * <p>
 * 解决：为 LocalDateTime 注册一个容错反序列化器，按顺序尝试多种常见格式。
 * 只影响「入参解析」，不改变出参格式，也不改动任何实体/DTO 代码。
 */
@Configuration
public class JacksonConfig {

    /** 依次尝试的时间格式，命中即返回 */
    private static final DateTimeFormatter[] PATTERNS = new DateTimeFormatter[]{
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"),
            DateTimeFormatter.ISO_LOCAL_DATE_TIME
    };

    @Bean
    public Jackson2ObjectMapperBuilderCustomizer lenientLocalDateTimeCustomizer() {
        return builder -> builder.deserializerByType(LocalDateTime.class, new JsonDeserializer<LocalDateTime>() {
            @Override
            public LocalDateTime deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
                String text = p.getText() == null ? "" : p.getText().trim();
                if (text.isEmpty()) {
                    return null;
                }
                for (DateTimeFormatter formatter : PATTERNS) {
                    try {
                        return LocalDateTime.parse(text, formatter);
                    } catch (DateTimeParseException ignored) {
                        // 换下一种格式继续尝试
                    }
                }
                try {
                    return LocalDateTime.parse(text.replace(' ', 'T'));
                } catch (DateTimeParseException e) {
                    throw new IOException("无法解析时间[" + text
                            + "]，支持格式：2026-10-21 21:12:00 或 2026-10-21T21:12:00");
                }
            }
        });
    }
}
