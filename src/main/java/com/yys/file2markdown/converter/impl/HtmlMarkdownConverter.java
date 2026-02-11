package com.yys.file2markdown.converter.impl;

import com.vladsch.flexmark.html2md.converter.FlexmarkHtmlConverter;
import com.yys.file2markdown.converter.ConvertResult;
import com.yys.file2markdown.converter.FileConverter;
import com.yys.file2markdown.converter.util.EncodingDetector;
import com.yys.file2markdown.converter.util.MarkdownBuilder;
import com.yys.file2markdown.exception.ConversionException;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.safety.Safelist;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.nio.charset.Charset;
import java.util.Set;

/**
 * HTML 文件转 Markdown 转换器
 * <p>
 * 参考 Python 实现: general_utils.py 中的 html_to_markdown() 函数
 * 使用 Jsoup 清洗 HTML + flexmark-java 的 FlexmarkHtmlConverter 转为 Markdown
 * </p>
 */
@Slf4j
@Component
public class HtmlMarkdownConverter implements FileConverter {

    @Override
    public Set<String> supportedExtensions() {
        return Set.of("html", "htm");
    }

    @Override
    public ConvertResult convert(InputStream inputStream, String fileName) throws ConversionException {
        long start = System.currentTimeMillis();

        try {
            byte[] bytes = inputStream.readAllBytes();
            Charset charset = EncodingDetector.detect(bytes);
            String htmlContent = new String(bytes, charset);

            String markdown = htmlToMarkdown(htmlContent);

            return ConvertResult.builder()
                    .markdown(markdown)
                    .fileName(fileName)
                    .fileType("html")
                    .convertTimeMs(System.currentTimeMillis() - start)
                    .build();

        } catch (Exception e) {
            throw new ConversionException("HTML 文件转换失败: " + fileName, e);
        }
    }

    /**
     * 将 HTML 内容转为 Markdown
     * 此方法也被 EmlMarkdownConverter 调用
     */
    public String htmlToMarkdown(String htmlContent) {
        if (htmlContent == null || htmlContent.isBlank()) {
            return "";
        }

        // 1. 使用 Jsoup 解析和清洗 HTML
        Document doc = Jsoup.parse(htmlContent);
        // 提取 body 内容
        String bodyHtml = doc.body().html();

        // 2. 使用 flexmark 将 HTML 转为 Markdown
        FlexmarkHtmlConverter converter = FlexmarkHtmlConverter.builder().build();
        String markdown = converter.convert(bodyHtml);

        // 3. 清理: 去除多余空行
        markdown = markdown.replaceAll("\n{3,}", "\n\n").trim();

        return markdown;
    }
}

