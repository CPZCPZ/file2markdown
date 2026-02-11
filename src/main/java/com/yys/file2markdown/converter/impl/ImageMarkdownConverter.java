package com.yys.file2markdown.converter.impl;

import com.yys.file2markdown.config.AppConfig;
import com.yys.file2markdown.converter.ConvertResult;
import com.yys.file2markdown.converter.FileConverter;
import com.yys.file2markdown.converter.util.ImagePreprocessor;
import com.yys.file2markdown.converter.util.MarkdownBuilder;
import com.yys.file2markdown.exception.ConversionException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.sourceforge.tess4j.Tesseract;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.*;

/**
 * 图片 (jpg / jpeg / png) 转 Markdown 转换器
 * <p>
 * 处理流程:
 * 1. 读取图片
 * 2. 图片预处理 (放大/灰度/对比度增强/二值化/降噪)
 * 3. Tess4J (Tesseract OCR) 识别文字
 * 4. 构建 Markdown 输出
 * </p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ImageMarkdownConverter implements FileConverter {

    private final AppConfig appConfig;

    @Override
    public Set<String> supportedExtensions() {
        return Set.of("jpg", "jpeg", "png");
    }

    @Override
    public ConvertResult convert(InputStream inputStream, String fileName) throws ConversionException {
        long start = System.currentTimeMillis();
        String ext = fileName.substring(fileName.lastIndexOf('.') + 1).toLowerCase();

        try {
            BufferedImage image = ImageIO.read(inputStream);
            if (image == null) {
                throw new ConversionException("无法读取图片文件: " + fileName);
            }

            log.info("开始处理图片: {} ({}x{})", fileName, image.getWidth(), image.getHeight());

            // ★ 图片预处理: 放大 + 灰度 + 对比度增强 + 二值化 + 降噪
            BufferedImage preprocessed = ImagePreprocessor.preprocess(image);

            // 创建 Tesseract 实例
            Tesseract tesseract = new Tesseract();
            tesseract.setDatapath(appConfig.getTesseract().getDataPath());
            tesseract.setLanguage(appConfig.getTesseract().getLanguage());
            tesseract.setOcrEngineMode(1);
            tesseract.setPageSegMode(3);

            // ★ 额外参数优化 OCR 质量
            tesseract.setTessVariable("preserve_interword_spaces", "1");

            // OCR 识别 (使用预处理后的图片)
            String ocrText = tesseract.doOCR(preprocessed);
            ocrText = ocrText.trim();

            // 构建 Markdown
            MarkdownBuilder md = new MarkdownBuilder();
            md.heading(1, "图片文件: " + fileName);
            md.paragraph("**图片尺寸:** " + image.getWidth() + " × " + image.getHeight() + " px");

            if (!ocrText.isEmpty()) {
                md.heading(2, "OCR 识别内容");
                md.paragraph(ocrText);
            } else {
                md.paragraph("> ⚠️ OCR 未识别到有效文字内容（可能是纯图片/图表/照片等非文本内容）");
            }

            long elapsed = System.currentTimeMillis() - start;
            log.info("图片 OCR 完成: {} (识别 {} 字符, 耗时 {}ms)", fileName, ocrText.length(), elapsed);

            return ConvertResult.builder()
                    .markdown(md.build())
                    .fileName(fileName)
                    .fileType(ext)
                    .convertTimeMs(elapsed)
                    .build();

        } catch (ConversionException e) {
            throw e;
        } catch (Exception e) {
            throw new ConversionException("图片 OCR 转换失败: " + fileName, e);
        }
    }
}
