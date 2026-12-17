package com.hbcit.smartag.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.io.File;

/**
 * 静态资源映射：把本地上传目录暴露成 /uploads/** 访问路径，
 * 否则前端拿到的 /uploads/xxx.jpg 会被当成 Controller 路径而 404。
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Value("${smartag.upload-dir:uploads}")
    private String uploadDir;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String location = "file:" + new File(uploadDir).getAbsolutePath() + File.separator;
        registry.addResourceHandler("/uploads/**").addResourceLocations(location);
    }
}
