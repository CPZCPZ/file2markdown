package com.yys.file2markdown.converter.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.yys.file2markdown.converter.ConvertResult;
import com.yys.file2markdown.converter.FileConverter;
import com.yys.file2markdown.converter.util.EncodingDetector;
import com.yys.file2markdown.converter.util.MarkdownBuilder;
import com.yys.file2markdown.exception.ConversionException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.nio.charset.Charset;
import java.util.*;

/**
 * JSON 文件转 Markdown 转换器
 * <p>
 * 直接将 JSON 原始内容以格式化后的代码块方式嵌入 Markdown,
 * 保持 JSON 数据的原始结构和可读性。
 * </p>
 */
@Slf4j
@Component
public class JsonMarkdownConverter implements FileConverter {

    private static final ObjectMapper objectMapper = new ObjectMapper()
            .enable(SerializationFeature.INDENT_OUTPUT);

    @Override
    public Set<String> supportedExtensions() {
        return Set.of("json");
    }

    @Override
    public ConvertResult convert(InputStream inputStream, String fileName) throws ConversionException {
        long start = System.currentTimeMillis();

        try {
            byte[] bytes = inputStream.readAllBytes();
            Charset charset = EncodingDetector.detect(bytes);
            String content = new String(bytes, charset);

            // 尝试格式化 JSON (美化缩进), 如果解析失败则保持原样
            String formattedJson;
            try {
                Object jsonObj = objectMapper.readValue(content, Object.class);
                formattedJson = objectMapper.writeValueAsString(jsonObj);
            } catch (Exception e) {
                // JSON 格式不规范时, 保留原始内容
                log.debug("JSON 格式化失败, 保留原始内容: {}", e.getMessage());
                formattedJson = content;
            }

            // 直接以 ```json 代码块方式包裹
            MarkdownBuilder md = new MarkdownBuilder();
            md.codeBlock("json", formattedJson);

            return ConvertResult.builder()
                    .markdown(md.build())
                    .fileName(fileName)
                    .fileType("json")
                    .convertTimeMs(System.currentTimeMillis() - start)
                    .build();

        } catch (Exception e) {
            throw new ConversionException("JSON 文件转换失败: " + fileName, e);
        }
    }
}
