package com.yys.file2markdown.converter.impl;

import com.yys.file2markdown.converter.ConvertResult;
import com.yys.file2markdown.converter.FileConverter;
import com.yys.file2markdown.converter.util.MarkdownBuilder;
import com.yys.file2markdown.converter.util.TableToMarkdown;
import com.yys.file2markdown.exception.ConversionException;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.hslf.usermodel.*;
import org.apache.poi.xslf.usermodel.*;
import org.springframework.stereotype.Component;

import java.io.*;
import java.util.*;

/**
 * PowerPoint (ppt / pptx) 转 Markdown 转换器
 * <p>
 * 增强功能:
 * - 识别幻灯片中的标题和正文层级
 * - 保留列表结构 (缩进、编号)
 * - 保留文本格式 (粗体、斜体)
 * </p>
 */
@Slf4j
@Component
public class PptxMarkdownConverter implements FileConverter {

    @Override
    public Set<String> supportedExtensions() {
        return Set.of("pptx", "ppt");
    }

    @Override
    public ConvertResult convert(InputStream inputStream, String fileName) throws ConversionException {
        long start = System.currentTimeMillis();
        String ext = fileName.substring(fileName.lastIndexOf('.') + 1).toLowerCase();

        try {
            String markdown;
            if ("pptx".equals(ext)) {
                markdown = convertPptx(inputStream, fileName);
            } else {
                markdown = convertPpt(inputStream, fileName);
            }

            return ConvertResult.builder()
                    .markdown(markdown)
                    .fileName(fileName)
                    .fileType(ext)
                    .convertTimeMs(System.currentTimeMillis() - start)
                    .build();

        } catch (Exception e) {
            throw new ConversionException("PPT 文件转换失败: " + fileName, e);
        }
    }

    // ======================== PPTX 处理 ========================

    private String convertPptx(InputStream inputStream, String fileName) throws Exception {
        MarkdownBuilder md = new MarkdownBuilder();

        try (XMLSlideShow pptx = new XMLSlideShow(inputStream)) {
            List<XSLFSlide> slides = pptx.getSlides();

            for (int i = 0; i < slides.size(); i++) {
                XSLFSlide slide = slides.get(i);
                int slideNumber = i + 1;

                md.heading(2, "Slide " + slideNumber);

                boolean hasContent = false;

                // 按 Shape 分组处理: 先标题, 后正文, 再表格
                for (XSLFShape shape : slide.getShapes()) {
                    if (shape instanceof XSLFTextShape textShape) {
                        // 判断是否为标题占位符
                        boolean isTitle = isXSLFTitleShape(textShape);

                        for (XSLFTextParagraph paragraph : textShape.getTextParagraphs()) {
                            String text = paragraph.getText().trim();
                            if (text.isEmpty()) continue;
                            hasContent = true;

                            if (isTitle) {
                                md.heading(3, text);
                                isTitle = false; // 只有第一段是标题
                            } else {
                                // 检查缩进级别 (PPT 中的列表缩进)
                                int indentLevel = paragraph.getIndentLevel();
                                boolean isBullet = paragraph.isBullet();

                                // 构建格式化文本
                                String formattedText = buildPptxParagraphText(paragraph);

                                if (isBullet || indentLevel > 0) {
                                    // 列表项
                                    if (isOrderedBullet(paragraph)) {
                                        md.orderedListItem(indentLevel, 1, formattedText);
                                    } else {
                                        md.listItem(indentLevel, formattedText);
                                    }
                                } else {
                                    md.paragraph(formattedText);
                                }
                            }
                        }
                    } else if (shape instanceof XSLFTable table) {
                        hasContent = true;
                        md.tableRaw(extractPptxTable(table));
                    }
                }

                // 提取备注
                XSLFNotes notes = slide.getNotes();
                if (notes != null) {
                    StringBuilder notesText = new StringBuilder();
                    for (XSLFShape shape : notes.getShapes()) {
                        if (shape instanceof XSLFTextShape textShape) {
                            String text = textShape.getText().trim();
                            if (!text.isEmpty() && !text.equals(String.valueOf(slideNumber))) {
                                notesText.append(text).append("\n");
                            }
                        }
                    }
                    if (!notesText.isEmpty()) {
                        md.blockquote("备注: " + notesText.toString().trim());
                    }
                }

                if (hasContent) {
                    md.separator();
                }
            }
        }

        return md.build();
    }

    /**
     * 判断 PPTX 文本框是否为标题占位符
     */
    private boolean isXSLFTitleShape(XSLFTextShape textShape) {
        try {
            // 通过占位符类型判断
            if (textShape instanceof XSLFAutoShape) {
                // 检查文本框名称
                String shapeName = textShape.getShapeName();
                if (shapeName != null) {
                    String lower = shapeName.toLowerCase();
                    if (lower.contains("title") || lower.contains("标题")) {
                        return true;
                    }
                }
            }
            // 检查字体大小 - 标题通常字体较大
            if (!textShape.getTextParagraphs().isEmpty()) {
                XSLFTextParagraph firstPara = textShape.getTextParagraphs().get(0);
                if (!firstPara.getTextRuns().isEmpty()) {
                    double fontSize = firstPara.getTextRuns().get(0).getFontSize();
                    if (fontSize >= 24) return true;
                }
            }
        } catch (Exception e) {
            // 忽略
        }
        return false;
    }

    /**
     * 判断是否为有序列表
     */
    private boolean isOrderedBullet(XSLFTextParagraph paragraph) {
        try {
            String bulletChar = paragraph.getBulletCharacter();
            if (bulletChar != null) {
                // 如果 bullet 字符是数字或字母, 则为有序列表
                return bulletChar.matches("[0-9a-zA-Z].*");
            }
        } catch (Exception e) {
            // 忽略
        }
        return false;
    }

    /**
     * 构建 PPTX 段落文本 (保留格式)
     */
    private String buildPptxParagraphText(XSLFTextParagraph paragraph) {
        StringBuilder text = new StringBuilder();
        for (XSLFTextRun run : paragraph.getTextRuns()) {
            String runText = run.getRawText();
            if (runText == null || runText.isEmpty()) continue;

            boolean bold = run.isBold();
            boolean italic = run.isItalic();
            boolean strikethrough = run.isStrikethrough();

            String formatted = runText;
            if (bold && italic) {
                formatted = "***" + formatted + "***";
            } else if (bold) {
                formatted = "**" + formatted + "**";
            } else if (italic) {
                formatted = "*" + formatted + "*";
            }
            if (strikethrough) {
                formatted = "~~" + formatted + "~~";
            }

            text.append(formatted);
        }
        return text.toString().trim();
    }

    /**
     * 提取 PPTX 表格为 Markdown
     */
    private String extractPptxTable(XSLFTable table) {
        List<List<String>> data = new ArrayList<>();
        for (XSLFTableRow row : table.getRows()) {
            List<String> rowData = new ArrayList<>();
            for (XSLFTableCell cell : row.getCells()) {
                String text = TableToMarkdown.cleanCellContent(cell.getText());
                rowData.add(text);
            }
            data.add(rowData);
        }
        return TableToMarkdown.convert(data);
    }

    // ======================== PPT 处理 (旧格式) ========================

    private String convertPpt(InputStream inputStream, String fileName) throws Exception {
        MarkdownBuilder md = new MarkdownBuilder();

        try (HSLFSlideShow ppt = new HSLFSlideShow(inputStream)) {
            List<HSLFSlide> slides = ppt.getSlides();

            for (int i = 0; i < slides.size(); i++) {
                HSLFSlide slide = slides.get(i);
                int slideNumber = i + 1;

                md.heading(2, "Slide " + slideNumber);

                boolean hasContent = false;

                // 提取文本内容
                for (HSLFShape shape : slide.getShapes()) {
                    if (shape instanceof HSLFTextShape textShape) {
                        boolean isTitle = false;
                        try {
                            String shapeName = textShape.getShapeName();
                            if (shapeName != null && shapeName.toLowerCase().contains("title")) {
                                isTitle = true;
                            }
                        } catch (Exception e) { /* 忽略 */ }

                        for (HSLFTextParagraph paragraph : textShape.getTextParagraphs()) {
                            // HSLFTextParagraph.getText() 是静态方法, 需要传入列表
                            StringBuilder paraTextBuilder = new StringBuilder();
                            for (HSLFTextRun run : paragraph.getTextRuns()) {
                                String runRaw = run.getRawText();
                                if (runRaw != null) paraTextBuilder.append(runRaw);
                            }
                            String text = paraTextBuilder.toString().trim();
                            if (text.isEmpty()) continue;
                            hasContent = true;

                            if (isTitle) {
                                md.heading(3, text);
                                isTitle = false;
                            } else {
                                // 检查列表
                                boolean isBullet = paragraph.isBullet();
                                int indent = paragraph.getIndentLevel();

                                // 构建格式化文本
                                StringBuilder formattedText = new StringBuilder();
                                for (HSLFTextRun run : paragraph.getTextRuns()) {
                                    String runText = run.getRawText();
                                    if (runText == null || runText.isEmpty()) continue;

                                    if (run.isBold() && run.isItalic()) {
                                        formattedText.append("***").append(runText).append("***");
                                    } else if (run.isBold()) {
                                        formattedText.append("**").append(runText).append("**");
                                    } else if (run.isItalic()) {
                                        formattedText.append("*").append(runText).append("*");
                                    } else {
                                        formattedText.append(runText);
                                    }
                                }

                                String finalText = formattedText.toString().trim();
                                if (!finalText.isEmpty()) {
                                    if (isBullet || indent > 0) {
                                        md.listItem(indent, finalText);
                                    } else {
                                        md.paragraph(finalText);
                                    }
                                }
                            }
                        }
                    } else if (shape instanceof HSLFTable table) {
                        hasContent = true;
                        md.tableRaw(extractPptTable(table));
                    }
                }

                // 提取备注
                HSLFNotes notes = slide.getNotes();
                if (notes != null) {
                    StringBuilder notesText = new StringBuilder();
                    for (HSLFShape shape : notes.getShapes()) {
                        if (shape instanceof HSLFTextShape textShape) {
                            String text = textShape.getText();
                            if (text != null && !text.trim().isEmpty() && !text.trim().equals(String.valueOf(slideNumber))) {
                                notesText.append(text.trim()).append("\n");
                            }
                        }
                    }
                    if (!notesText.isEmpty()) {
                        md.blockquote("备注: " + notesText.toString().trim());
                    }
                }

                if (hasContent) {
                    md.separator();
                }
            }
        }

        return md.build();
    }

    /**
     * 提取 PPT (旧版) 表格
     */
    private String extractPptTable(HSLFTable table) {
        List<List<String>> data = new ArrayList<>();
        for (int r = 0; r < table.getNumberOfRows(); r++) {
            List<String> rowData = new ArrayList<>();
            for (int c = 0; c < table.getNumberOfColumns(); c++) {
                HSLFTableCell cell = table.getCell(r, c);
                String text = cell != null ? TableToMarkdown.cleanCellContent(cell.getText()) : "";
                rowData.add(text);
            }
            data.add(rowData);
        }
        return TableToMarkdown.convert(data);
    }
}
