package com.yys.file2markdown.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 应用全局配置
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "file2markdown")
public class AppConfig {

    /** 临时文件存储路径 */
    private String tempDir;

    /** 图片输出目录 */
    private String imageOutputDir;

    /** Tesseract OCR 配置 */
    private TesseractConfig tesseract = new TesseractConfig();

    /** PDF 配置 */
    private PdfConfig pdf = new PdfConfig();

    /** Vosk 语音识别配置 */
    private VoskConfig vosk = new VoskConfig();

    /** 异步配置 */
    private AsyncConfig async = new AsyncConfig();

    @Data
    public static class TesseractConfig {
        private String dataPath = "/usr/share/tesseract-ocr/5/tessdata";
        private String language = "chi_sim+eng";
    }

    @Data
    public static class PdfConfig {
        /** 扫描件检测阈值: 文字数低于此值视为扫描件 */
        private int scanTextThreshold = 20;
        /** OCR 渲染 DPI */
        private int ocrDpi = 300;
    }

    @Data
    public static class VoskConfig {
        /** 默认识别语言 */
        private String defaultLanguage = "zh";
        /** 模型基础目录 (自动扫描 model-{lang} 子目录) */
        private String modelBaseDir = "/opt/vosk";
        /** 显式配置: 语言 → 模型路径映射 (优先级高于自动扫描) */
        private Map<String, String> models = new LinkedHashMap<>();
        /** 采样率 (Hz) */
        private float sampleRate = 16000;
        /** 向后兼容: 单模型路径 */
        private String modelPath;
    }

    @Data
    public static class AsyncConfig {
        private int corePoolSize = 4;
        private int maxPoolSize = 8;
        private int queueCapacity = 100;
    }
}

