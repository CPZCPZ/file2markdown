package com.yys.file2markdown.converter.impl;

import com.yys.file2markdown.converter.ConvertResult;
import com.yys.file2markdown.converter.FileConverter;
import com.yys.file2markdown.converter.util.MarkdownBuilder;
import com.yys.file2markdown.exception.ConversionException;
import jakarta.mail.BodyPart;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.util.*;

/**
 * EML 邮件文件转 Markdown 转换器
 * <p>
 * 使用 Jakarta Mail 解析邮件头 (From/To/Subject/Date)、
 * 提取纯文本和 HTML 正文，HTML 正文通过 HtmlMarkdownConverter 进一步转换。
 * </p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EmlMarkdownConverter implements FileConverter {

    private final HtmlMarkdownConverter htmlConverter;

    @Override
    public Set<String> supportedExtensions() {
        return Set.of("eml");
    }

    @Override
    public ConvertResult convert(InputStream inputStream, String fileName) throws ConversionException {
        long start = System.currentTimeMillis();

        try {
            // 创建 Session 和解析 MimeMessage
            Session session = Session.getDefaultInstance(new Properties());
            MimeMessage message = new MimeMessage(session, inputStream);

            MarkdownBuilder md = new MarkdownBuilder();
            md.heading(1, "邮件: " + fileName);

            // 提取邮件头
            md.heading(2, "邮件信息");
            md.listItem("**发件人:** " + getHeader(message, "From"));
            md.listItem("**收件人:** " + getHeader(message, "To"));
            String cc = getHeader(message, "Cc");
            if (!cc.isEmpty()) {
                md.listItem("**抄送:** " + cc);
            }
            md.listItem("**主题:** " + (message.getSubject() != null ? message.getSubject() : "(无主题)"));
            md.listItem("**日期:** " + getHeader(message, "Date"));
            md.newLine();

            // 提取正文
            md.heading(2, "邮件正文");
            String bodyContent = extractEmailBody(message);
            if (!bodyContent.isBlank()) {
                md.paragraph(bodyContent);
            } else {
                md.paragraph("(邮件正文为空)");
            }

            // 列出附件
            List<String> attachments = extractAttachmentNames(message);
            if (!attachments.isEmpty()) {
                md.heading(2, "附件列表");
                for (String attachment : attachments) {
                    md.listItem(attachment);
                }
                md.newLine();
            }

            return ConvertResult.builder()
                    .markdown(md.build())
                    .fileName(fileName)
                    .fileType("eml")
                    .convertTimeMs(System.currentTimeMillis() - start)
                    .build();

        } catch (Exception e) {
            throw new ConversionException("EML 邮件转换失败: " + fileName, e);
        }
    }

    /**
     * 提取邮件正文 (优先纯文本, 其次 HTML 转 Markdown)
     */
    private String extractEmailBody(MimeMessage message) throws Exception {
        Object content = message.getContent();

        if (content instanceof String textContent) {
            // 纯文本邮件
            String contentType = message.getContentType().toLowerCase();
            if (contentType.contains("text/html")) {
                return htmlConverter.htmlToMarkdown(textContent);
            }
            return textContent;
        } else if (content instanceof MimeMultipart multipart) {
            return extractFromMultipart(multipart);
        }

        return "";
    }

    /**
     * 从 Multipart 中提取文本内容
     */
    private String extractFromMultipart(MimeMultipart multipart) throws Exception {
        String plainText = "";
        String htmlText = "";

        for (int i = 0; i < multipart.getCount(); i++) {
            BodyPart part = multipart.getBodyPart(i);
            String contentType = part.getContentType().toLowerCase();

            if (part.getContent() instanceof MimeMultipart nestedMultipart) {
                String nested = extractFromMultipart(nestedMultipart);
                if (!nested.isEmpty()) {
                    return nested;
                }
            } else if (contentType.contains("text/plain") && part.getContent() instanceof String text) {
                plainText = text;
            } else if (contentType.contains("text/html") && part.getContent() instanceof String html) {
                htmlText = html;
            }
        }

        // 优先使用纯文本, 其次将 HTML 转为 Markdown
        if (!plainText.isBlank()) {
            return plainText;
        }
        if (!htmlText.isBlank()) {
            return htmlConverter.htmlToMarkdown(htmlText);
        }
        return "";
    }

    /**
     * 提取附件名称列表
     */
    private List<String> extractAttachmentNames(MimeMessage message) throws Exception {
        List<String> attachments = new ArrayList<>();
        Object content = message.getContent();
        if (content instanceof MimeMultipart multipart) {
            collectAttachmentNames(multipart, attachments);
        }
        return attachments;
    }

    private void collectAttachmentNames(MimeMultipart multipart, List<String> attachments) throws Exception {
        for (int i = 0; i < multipart.getCount(); i++) {
            BodyPart part = multipart.getBodyPart(i);
            if (part.getFileName() != null) {
                attachments.add(part.getFileName());
            }
            if (part.getContent() instanceof MimeMultipart nested) {
                collectAttachmentNames(nested, attachments);
            }
        }
    }

    private String getHeader(MimeMessage message, String headerName) {
        try {
            String[] values = message.getHeader(headerName);
            if (values != null && values.length > 0) {
                return String.join(", ", values);
            }
        } catch (Exception e) {
            log.debug("获取邮件头 {} 失败", headerName);
        }
        return "";
    }
}

