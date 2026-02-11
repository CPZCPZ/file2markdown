package com.yys.file2markdown.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web 配置: CORS 跨域支持 + 静态资源映射
 */
@Configuration
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {

    private final AppConfig appConfig;

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOriginPatterns("*")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(true)
                .maxAge(3600);
    }

    /**
     * 映射图片输出目录为 /images/** 静态资源
     * 使转换过程中提取的图片可以通过 HTTP 访问
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String imageDir = appConfig.getImageOutputDir();
        // 确保路径以 / 结尾
        if (!imageDir.endsWith("/")) {
            imageDir += "/";
        }
        // 如果是相对路径, 转为 file: 协议
        if (!imageDir.startsWith("file:") && !imageDir.startsWith("/")) {
            imageDir = "file:./" + imageDir;
        } else if (imageDir.startsWith("/")) {
            imageDir = "file:" + imageDir;
        }

        registry.addResourceHandler("/images/**")
                .addResourceLocations(imageDir)
                .setCachePeriod(3600);
    }
}

