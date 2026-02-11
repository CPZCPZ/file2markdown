package com.yys.file2markdown.converter.impl;

import com.yys.file2markdown.config.AppConfig;
import com.yys.file2markdown.converter.ConvertResult;
import com.yys.file2markdown.converter.FileConverter;
import com.yys.file2markdown.converter.util.MarkdownBuilder;
import com.yys.file2markdown.converter.util.OmmlToLatexConverter;
import com.yys.file2markdown.converter.util.TableToMarkdown;
import com.yys.file2markdown.exception.ConversionException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.hwpf.HWPFDocument;
import org.apache.poi.hwpf.model.PicturesTable;
import org.apache.poi.hwpf.usermodel.*;
import org.apache.poi.xwpf.usermodel.*;
import org.apache.xmlbeans.XmlCursor;
import org.apache.xmlbeans.XmlObject;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTDrawing;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTR;
import org.springframework.stereotype.Component;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/**
 * Word 文档 (doc / docx) 转 Markdown 转换器
 * <p>
 * 增强功能:
 * - 保留文档层次结构 (标题、列表、缩进)
 * - 保留文本格式 (粗体、斜体)
 * - 内联图片引用 (在正确位置插入图片)
 * - 数学公式 OMML → LaTeX 转换
 * </p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DocxMarkdownConverter implements FileConverter {

    private final AppConfig appConfig;

    @Override
    public Set<String> supportedExtensions() {
        return Set.of("docx", "doc");
    }

    @Override
    public ConvertResult convert(InputStream inputStream, String fileName) throws ConversionException {
        long start = System.currentTimeMillis();
        String ext = fileName.substring(fileName.lastIndexOf('.') + 1).toLowerCase();

        try {
            String markdown;
            List<String> images;

            if ("docx".equals(ext)) {
                var result = convertDocx(inputStream, fileName);
                markdown = result.markdown;
                images = result.images;
            } else {
                var result = convertDoc(inputStream, fileName);
                markdown = result.markdown;
                images = result.images;
            }

            return ConvertResult.builder()
                    .markdown(markdown)
                    .images(images)
                    .fileName(fileName)
                    .fileType(ext)
                    .convertTimeMs(System.currentTimeMillis() - start)
                    .build();
        } catch (Exception e) {
            throw new ConversionException("Word 文档转换失败: " + fileName, e);
        }
    }

    // ======================== DOCX 处理 (OOXML 格式) ========================

    private InternalResult convertDocx(InputStream inputStream, String fileName) throws Exception {
        MarkdownBuilder md = new MarkdownBuilder();
        List<String> images = new ArrayList<>();

        try (XWPFDocument document = new XWPFDocument(inputStream)) {
            // 预先保存所有图片, 建立映射关系
            Map<String, String> pictureMap = saveDocxImages(document, fileName);
            images.addAll(pictureMap.values());

            // 用于追踪列表状态
            boolean inList = false;
            String lastNumId = null;

            // 按顺序遍历文档体元素
            for (IBodyElement element : document.getBodyElements()) {
                if (element instanceof XWPFParagraph paragraph) {
                    // 检查是否为列表项
                    String numId = getNumId(paragraph);
                    boolean isList = numId != null;

                    // 如果从列表切换到非列表, 结束列表
                    if (inList && !isList) {
                        md.endList();
                        inList = false;
                        lastNumId = null;
                    }

                    if (isList) {
                        // 如果是新列表 (不同的 numId), 先结束上一个列表
                        if (inList && !numId.equals(lastNumId)) {
                            md.endList();
                        }
                        inList = true;
                        lastNumId = numId;
                        processListItem(paragraph, md, pictureMap);
                    } else {
                        processParagraph(paragraph, md, pictureMap);
                    }
                } else if (element instanceof XWPFTable table) {
                    if (inList) {
                        md.endList();
                        inList = false;
                        lastNumId = null;
                    }
                    processTable(table, md);
                }
            }

            // 结束最后的列表
            if (inList) {
                md.endList();
            }
        }

        return new InternalResult(md.build(), images);
    }

    /**
     * 获取段落的列表编号 ID
     */
    private String getNumId(XWPFParagraph paragraph) {
        try {
            var numID = paragraph.getNumID();
            if (numID != null) {
                return numID.toString();
            }
        } catch (Exception e) {
            // 忽略
        }
        return null;
    }

    /**
     * 处理列表项段落
     */
    private void processListItem(XWPFParagraph paragraph, MarkdownBuilder md, Map<String, String> pictureMap) {
        String text = buildParagraphContent(paragraph, md, pictureMap, false);
        if (text.isBlank()) return;

        // 获取缩进级别
        int indent = 0;
        try {
            var ilvl = paragraph.getNumIlvl();
            if (ilvl != null) {
                indent = ilvl.intValue();
            }
        } catch (Exception e) {
            // 忽略
        }

        // 判断是有序列表还是无序列表
        String numFmt = getNumFmt(paragraph);
        if (isOrderedFormat(numFmt)) {
            md.orderedListItem(indent, 1, text);
        } else {
            md.listItem(indent, text);
        }
    }

    /**
     * 获取段落的列表编号格式
     */
    private String getNumFmt(XWPFParagraph paragraph) {
        try {
            String numFmt = paragraph.getNumFmt();
            if (numFmt != null) return numFmt;
        } catch (Exception e) {
            // 忽略
        }
        return "bullet";
    }

    /**
     * 判断是否为有序列表格式
     */
    private boolean isOrderedFormat(String numFmt) {
        if (numFmt == null) return false;
        return switch (numFmt.toLowerCase()) {
            case "decimal", "decimalzero", "upperletter", "lowerletter",
                 "upperroman", "lowerroman", "ordinal", "cardinaltext",
                 "ordinaltext", "chinesecounting", "chineselegalfullwidth",
                 "chinesecountingthousand", "japanesecounting",
                 "aiueo", "iroha" -> true;
            default -> false;
        };
    }

    /**
     * 处理段落: 识别标题级别、文本格式、超链接、图片引用、数学公式
     */
    private void processParagraph(XWPFParagraph paragraph, MarkdownBuilder md, Map<String, String> pictureMap) {
        // 先检查是否包含数学公式
        String mathLatex = extractMathFormulas(paragraph);

        String text = paragraph.getText().trim();
        boolean hasMath = mathLatex != null && !mathLatex.isEmpty();
        boolean hasText = !text.isEmpty();

        if (!hasText && !hasMath && !paragraphHasImages(paragraph)) return;

        // 判断标题级别
        int headingLevel = getHeadingLevel(paragraph);

        if (headingLevel > 0) {
            // 标题: 提取纯文本 (标题中一般不含复杂格式)
            String headingText = text;
            if (hasMath) {
                headingText = text.isEmpty() ? "$" + mathLatex + "$" : text;
            }
            md.heading(headingLevel, headingText);
        } else {
            // 正文段落: 逐 run 处理, 保留格式
            String content = buildParagraphContent(paragraph, md, pictureMap, true);

            // 如果有数学公式, 替换或追加
            if (hasMath) {
                if (content.isBlank()) {
                    // 纯公式段落 → 使用 display math
                    md.displayMath(mathLatex);
                } else {
                    // 混合段落 → 内联公式
                    content = content + " $" + mathLatex + "$";
                    md.paragraph(content);
                }
            } else if (!content.isBlank()) {
                md.paragraph(content);
            }
        }
    }

    /**
     * 构建段落内容 (保留格式: 粗体、斜体、超链接、内联图片)
     *
     * @param paragraph  段落
     * @param md         Markdown 构建器 (用于添加独立图片)
     * @param pictureMap 图片映射
     * @param handleImages 是否处理内联图片
     * @return 段落文本内容
     */
    private String buildParagraphContent(XWPFParagraph paragraph, MarkdownBuilder md,
                                         Map<String, String> pictureMap, boolean handleImages) {
        StringBuilder content = new StringBuilder();

        for (var irun : paragraph.getIRuns()) {
            if (irun instanceof XWPFHyperlinkRun hyperlinkRun) {
                // 超链接
                String url = "";
                try {
                    var hyperlink = hyperlinkRun.getHyperlink(paragraph.getDocument());
                    if (hyperlink != null) {
                        url = hyperlink.getURL();
                    }
                } catch (Exception e) {
                    // 忽略
                }
                String runText = hyperlinkRun.text();
                if (url != null && !url.isEmpty() && runText != null && !runText.isEmpty()) {
                    content.append("[").append(runText).append("](").append(url).append(")");
                } else if (runText != null) {
                    content.append(runText);
                }
            } else if (irun instanceof XWPFRun run) {
                // 检查是否有内联图片
                if (handleImages) {
                    List<XWPFPicture> pictures = run.getEmbeddedPictures();
                    for (XWPFPicture pic : pictures) {
                        String picFileName = pic.getPictureData().getFileName();
                        String imagePath = pictureMap.get(picFileName);
                        if (imagePath != null) {
                            content.append("![图片](").append(imagePath).append(")");
                        } else {
                            content.append("![图片](").append(picFileName).append(")");
                        }
                    }

                    // 检查 drawing 元素 (现代 DOCX 图片嵌入方式)
                    if (hasDrawingImages(run) && pictures.isEmpty()) {
                        // 有 drawing 图片但没有通过 getEmbeddedPictures 获取到
                        String drawingImagePath = findDrawingImagePath(run, pictureMap);
                        if (drawingImagePath != null) {
                            content.append("![图片](").append(drawingImagePath).append(")");
                        } else {
                            content.append("\n\n<!-- 图片占位符 -->\n![图片](image)\n\n");
                        }
                    }
                }

                // 文本内容
                String runText = run.text();
                if (runText != null && !runText.isEmpty()) {
                    // 应用格式
                    String formattedText = applyRunFormatting(run, runText);
                    content.append(formattedText);
                }
            }
        }

        return content.toString().trim();
    }

    /**
     * 应用 run 级别的文本格式
     */
    private String applyRunFormatting(XWPFRun run, String text) {
        if (text == null || text.isEmpty()) return "";

        boolean bold = false;
        boolean italic = false;
        boolean strikethrough = false;
        boolean code = false;

        try { bold = run.isBold(); } catch (Exception e) { /* 忽略 */ }
        try { italic = run.isItalic(); } catch (Exception e) { /* 忽略 */ }
        try { strikethrough = run.isStrikeThrough(); } catch (Exception e) { /* 忽略 */ }

        // 检查是否为等宽字体 (暗示代码)
        try {
            String fontFamily = run.getFontFamily();
            if (fontFamily != null) {
                String lower = fontFamily.toLowerCase();
                if (lower.contains("courier") || lower.contains("consolas") ||
                        lower.contains("mono") || lower.contains("menlo")) {
                    code = true;
                }
            }
        } catch (Exception e) { /* 忽略 */ }

        String result = text;

        if (code) {
            result = "`" + result + "`";
        } else {
            if (bold && italic) {
                result = "***" + result + "***";
            } else if (bold) {
                result = "**" + result + "**";
            } else if (italic) {
                result = "*" + result + "*";
            }
        }

        if (strikethrough) {
            result = "~~" + result + "~~";
        }

        return result;
    }

    /**
     * 检查 run 是否包含 drawing 图片
     */
    private boolean hasDrawingImages(XWPFRun run) {
        try {
            CTR ctr = run.getCTR();
            return ctr.getDrawingList() != null && !ctr.getDrawingList().isEmpty();
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 检查段落是否包含图片
     */
    private boolean paragraphHasImages(XWPFParagraph paragraph) {
        for (XWPFRun run : paragraph.getRuns()) {
            if (!run.getEmbeddedPictures().isEmpty()) return true;
            if (hasDrawingImages(run)) return true;
        }
        return false;
    }

    /**
     * 从 drawing 元素中查找图片路径
     */
    private String findDrawingImagePath(XWPFRun run, Map<String, String> pictureMap) {
        try {
            CTR ctr = run.getCTR();
            for (CTDrawing drawing : ctr.getDrawingList()) {
                // 遍历 drawing 的 XML 查找 blip 引用 (包含关系ID)
                String xml = drawing.xmlText();
                // 查找 r:embed 属性值
                int embedIdx = xml.indexOf("r:embed=\"");
                if (embedIdx >= 0) {
                    int start = embedIdx + 9;
                    int end = xml.indexOf("\"", start);
                    if (end > start) {
                        String relId = xml.substring(start, end);
                        // 通过关系ID查找图片
                        var part = run.getParent().getPart();
                        if (part != null) {
                            var rel = part.getRelationById(relId);
                            if (rel instanceof XWPFPictureData picData) {
                                String fileName = picData.getFileName();
                                return pictureMap.getOrDefault(fileName, fileName);
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.debug("查找 drawing 图片路径失败: {}", e.getMessage());
        }
        return null;
    }

    /**
     * 从段落中提取数学公式 (OMML → LaTeX)
     */
    private String extractMathFormulas(XWPFParagraph paragraph) {
        try {
            // 获取段落的底层 XML
            var ctp = paragraph.getCTP();
            String xml = ctp.xmlText();

            // 检查是否包含数学元素
            if (!xml.contains("oMath") && !xml.contains("m:oMath")) {
                return null;
            }

            // 使用 XmlCursor 查找所有 oMath 元素
            StringBuilder allLatex = new StringBuilder();
            XmlCursor cursor = ctp.newCursor();

            // 查找 m:oMath 或 m:oMathPara 元素
            if (cursor.toFirstChild()) {
                do {
                    String name = cursor.getName() != null ? cursor.getName().getLocalPart() : "";
                    if ("oMath".equals(name) || "oMathPara".equals(name)) {
                        XmlObject mathXml = cursor.getObject();
                        String mathXmlStr = mathXml.xmlText();
                        String latex = OmmlToLatexConverter.convert(mathXmlStr);
                        if (!latex.isEmpty()) {
                            if (!allLatex.isEmpty()) allLatex.append(" ");
                            allLatex.append(latex);
                        }
                    }
                } while (cursor.toNextSibling());
            }
            cursor.dispose();

            return allLatex.isEmpty() ? null : allLatex.toString();

        } catch (Exception e) {
            log.debug("提取数学公式失败: {}", e.getMessage());
            return null;
        }
    }

    /**
     * 获取段落的标题级别
     */
    private int getHeadingLevel(XWPFParagraph paragraph) {
        String style = paragraph.getStyle();
        if (style == null) return 0;
        style = style.toLowerCase();

        // 匹配 "Heading1" ~ "Heading6" 或 "heading 1" ~ "heading 6" 或数字
        for (int level = 1; level <= 6; level++) {
            if (style.equals("heading" + level) || style.equals("heading " + level)
                    || style.equals(String.valueOf(level))) {
                return level;
            }
        }

        // 额外匹配中文标题样式
        if (style.contains("标题") || style.contains("title")) {
            // 尝试提取数字
            for (int level = 1; level <= 6; level++) {
                if (style.contains(String.valueOf(level))) {
                    return level;
                }
            }
            return 1; // 默认为 h1
        }

        return 0;
    }

    /**
     * 处理表格
     */
    private void processTable(XWPFTable table, MarkdownBuilder md) {
        List<List<String>> data = new ArrayList<>();
        for (XWPFTableRow row : table.getRows()) {
            List<String> rowData = new ArrayList<>();
            for (XWPFTableCell cell : row.getTableCells()) {
                String cellText = TableToMarkdown.cleanCellContent(cell.getText());
                rowData.add(cellText);
            }
            data.add(rowData);
        }
        if (!data.isEmpty()) {
            md.tableRaw(TableToMarkdown.convert(data));
        }
    }

    /**
     * 保存 docx 中的图片并建立映射关系
     *
     * @return Map<图片文件名, Web可访问路径>
     */
    private Map<String, String> saveDocxImages(XWPFDocument document, String fileName) {
        Map<String, String> pictureMap = new LinkedHashMap<>();
        try {
            String sanitizedName = sanitizeFileName(fileName);
            Path imageDir = Path.of(appConfig.getImageOutputDir(), sanitizedName);
            Files.createDirectories(imageDir);

            int imageIndex = 0;
            for (XWPFPictureData pictureData : document.getAllPictures()) {
                imageIndex++;
                String ext = pictureData.suggestFileExtension();
                String imageName = "image_" + imageIndex + "." + ext;
                Path imagePath = imageDir.resolve(imageName);
                Files.write(imagePath, pictureData.getData());

                // 映射: 原始文件名 → Web 访问路径
                String webPath = "/images/" + sanitizedName + "/" + imageName;
                pictureMap.put(pictureData.getFileName(), webPath);
            }
        } catch (IOException e) {
            log.warn("提取 docx 图片失败: {}", e.getMessage());
        }
        return pictureMap;
    }

    // ======================== DOC 处理 (旧版二进制格式) ========================

    private InternalResult convertDoc(InputStream inputStream, String fileName) throws Exception {
        MarkdownBuilder md = new MarkdownBuilder();
        List<String> images = new ArrayList<>();

        try (HWPFDocument document = new HWPFDocument(inputStream)) {
            // 提取图片
            Map<String, String> imageMap = extractDocImages(document, fileName);
            images.addAll(imageMap.values());

            Range range = document.getRange();
            boolean inList = false;

            for (int i = 0; i < range.numParagraphs(); i++) {
                org.apache.poi.hwpf.usermodel.Paragraph para = range.getParagraph(i);
                String text = para.text().trim();
                // 去除特殊字符
                text = text.replaceAll("[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F]", "").trim();

                if (text.isEmpty()) {
                    if (inList) {
                        md.endList();
                        inList = false;
                    }
                    continue;
                }

                // 判断是否为标题 (HWPF 通过 getStyleIndex 判断)
                int styleIndex = para.getStyleIndex();

                // 检查是否为列表项
                boolean isList = para.isInList();
                if (isList) {
                    if (!inList) inList = true;

                    // 获取缩进级别
                    int indent = para.getIlvl();

                    // 简单判断有序/无序: 检查文本开头
                    if (text.matches("^\\d+[.)].+")) {
                        md.orderedListItem(indent, 1, text.replaceFirst("^\\d+[.)]\\s*", ""));
                    } else {
                        // 去除可能的列表符号
                        String cleanText = text.replaceFirst("^[•·\\-*○●◆■]\\s*", "");
                        md.listItem(indent, cleanText);
                    }
                } else {
                    if (inList) {
                        md.endList();
                        inList = false;
                    }

                    if (styleIndex >= 1 && styleIndex <= 6) {
                        md.heading(styleIndex, text);
                    } else {
                        // 处理文本格式
                        StringBuilder formattedText = new StringBuilder();
                        for (int r = 0; r < para.numCharacterRuns(); r++) {
                            CharacterRun charRun = para.getCharacterRun(r);
                            String runText = charRun.text().replaceAll("[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F]", "");
                            if (runText.isEmpty()) continue;

                            if (charRun.isBold() && charRun.isItalic()) {
                                formattedText.append("***").append(runText).append("***");
                            } else if (charRun.isBold()) {
                                formattedText.append("**").append(runText).append("**");
                            } else if (charRun.isItalic()) {
                                formattedText.append("*").append(runText).append("*");
                            } else if (charRun.isStrikeThrough()) {
                                formattedText.append("~~").append(runText).append("~~");
                            } else {
                                formattedText.append(runText);
                            }
                        }

                        String finalText = formattedText.toString().trim();
                        if (!finalText.isEmpty()) {
                            md.paragraph(finalText);
                        }
                    }
                }
            }

            if (inList) {
                md.endList();
            }
        }

        return new InternalResult(md.build(), images);
    }

    /**
     * 提取 doc 中的图片并建立映射
     */
    private Map<String, String> extractDocImages(HWPFDocument document, String fileName) {
        Map<String, String> imageMap = new LinkedHashMap<>();
        try {
            PicturesTable picturesTable = document.getPicturesTable();
            List<org.apache.poi.hwpf.usermodel.Picture> pictures = picturesTable.getAllPictures();

            if (pictures.isEmpty()) return imageMap;

            String sanitizedName = sanitizeFileName(fileName);
            Path imageDir = Path.of(appConfig.getImageOutputDir(), sanitizedName);
            Files.createDirectories(imageDir);

            int imageIndex = 0;
            for (org.apache.poi.hwpf.usermodel.Picture picture : pictures) {
                imageIndex++;
                String ext = picture.suggestFileExtension();
                String imageName = "image_" + imageIndex + "." + ext;
                Path imagePath = imageDir.resolve(imageName);
                Files.write(imagePath, picture.getContent());

                String webPath = "/images/" + sanitizedName + "/" + imageName;
                imageMap.put(String.valueOf(imageIndex), webPath);
            }
        } catch (Exception e) {
            log.warn("提取 doc 图片失败: {}", e.getMessage());
        }
        return imageMap;
    }

    private String sanitizeFileName(String fileName) {
        return fileName.replaceAll("[^a-zA-Z0-9._\\-\\u4e00-\\u9fa5]", "_");
    }

    /**
     * 内部结果容器
     */
    private record InternalResult(String markdown, List<String> images) {
    }
}
