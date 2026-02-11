package com.yys.file2markdown.converter.impl;

import com.yys.file2markdown.converter.ConvertResult;
import com.yys.file2markdown.converter.FileConverter;
import com.yys.file2markdown.converter.util.EncodingDetector;
import com.yys.file2markdown.converter.util.MarkdownBuilder;
import com.yys.file2markdown.exception.ConversionException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.nio.charset.Charset;
import java.util.Set;

/**
 * TXT 纯文本文件转 Markdown 转换器
 * <p>
 * 自动检测文件编码, 直接读取文本内容。
 * </p>
 */
@Slf4j
@Component
public class TxtMarkdownConverter implements FileConverter {

    @Override
    public Set<String> supportedExtensions() {
        return Set.of("txt");
    }

    @Override
    public ConvertResult convert(InputStream inputStream, String fileName) throws ConversionException {
        long start = System.currentTimeMillis();

        try {
            byte[] bytes = inputStream.readAllBytes();
            Charset charset = EncodingDetector.detect(bytes);
            log.debug("TXT [{}] 检测编码: {}", fileName, charset.name());

            String content = new String(bytes, charset);

            MarkdownBuilder md = new MarkdownBuilder();
            md.heading(1, fileName);
            md.paragraph(content.trim());

            return ConvertResult.builder()
                    .markdown(md.build())
                    .fileName(fileName)
                    .fileType("txt")
                    .convertTimeMs(System.currentTimeMillis() - start)
                    .build();

        } catch (Exception e) {
            throw new ConversionException("TXT 文件转换失败: " + fileName, e);
        }
    }
}

