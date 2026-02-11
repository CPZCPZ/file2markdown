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
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDResources;
import org.apache.pdfbox.pdmodel.graphics.PDXObject;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.pdfbox.text.TextPosition;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * PDF 转 Markdown 转换器 (增强版)
 * <p>
 * 核心增强:
 * 1. 通过字体大小分析自动检测标题层级
 * 2. 通过文本模式识别列表 (有序/无序)
 * 3. 提取 PDF 内嵌图片并在 Markdown 中插入引用
 * 4. 识别并转换常见数学符号
 * 5. 对扫描件页面使用 OCR
 * </p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PdfMarkdownConverter implements FileConverter {

    private final AppConfig appConfig;

    // 无序列表标记模式
    private static final Pattern UNORDERED_LIST_PATTERN =
            Pattern.compile("^\\s*[•·●○◆◇■□▪▸▹►▻\\-\\*]\\s+(.+)");
    // 有序列表标记模式
    private static final Pattern ORDERED_LIST_PATTERN =
            Pattern.compile("^\\s*(\\d+|[a-zA-Z]|[ivxlcdm]+)[.)）]\\s+(.+)");
    // 数学公式中常见的 Unicode 字符模式
    private static final Pattern MATH_UNICODE_PATTERN =
            Pattern.compile("[∑∏∫∬∭∮∂∇√∞±∓×÷≤≥≠≈≡∼≅∝≪≫⊂⊃⊆⊇∈∉∋∪∩∅∧∨¬∀∃→←↔⇒⇐⇔↦αβγδεζηθικλμνξπρστυφχψωΓΔΘΛΞΠΣΦΨΩ]");

    @Override
    public Set<String> supportedExtensions() {
        return Set.of("pdf");
    }

    @Override
    public ConvertResult convert(InputStream inputStream, String fileName) throws ConversionException {
        long start = System.currentTimeMillis();

        try {
            byte[] pdfBytes = inputStream.readAllBytes();
            var result = convertPdf(pdfBytes, fileName);

            return ConvertResult.builder()
                    .markdown(result.markdown)
                    .images(result.images)
                    .fileName(fileName)
                    .fileType("pdf")
                    .convertTimeMs(System.currentTimeMillis() - start)
                    .build();

        } catch (Exception e) {
            throw new ConversionException("PDF 文件转换失败: " + fileName, e);
        }
    }

    // ==================== 内部结果容器 ====================

    private record InternalResult(String markdown, List<String> images) {}

    /**
     * 结构化的行信息
     */
    private record LineInfo(float fontSize, float x, boolean isBold, String fontName) {}

    // ==================== 主转换逻辑 ====================

    private InternalResult convertPdf(byte[] pdfBytes, String fileName) throws Exception {
        MarkdownBuilder md = new MarkdownBuilder();
        List<String> allImages = new ArrayList<>();

        int textThreshold = appConfig.getPdf().getScanTextThreshold();
        int ocrDpi = appConfig.getPdf().getOcrDpi();

        int ocrPageCount = 0;
        int textPageCount = 0;

        try (PDDocument document = Loader.loadPDF(pdfBytes)) {
            int totalPages = document.getNumberOfPages();
            log.info("PDF [{}] 共 {} 页, 开始逐页处理...", fileName, totalPages);

            // 创建结构化文本提取器
            StructuredTextStripper stripper = new StructuredTextStripper();
            stripper.setSortByPosition(true);
            stripper.setLineSeparator("\n");
            stripper.setParagraphEnd("\n\n");
            stripper.setSpacingTolerance(0.5f);
            stripper.setAverageCharTolerance(0.3f);

            PDFRenderer renderer = new PDFRenderer(document);
            Tesseract tesseract = null;

            // 图片保存目录
            String sanitizedName = sanitizeFileName(fileName);
            Path imageDir = Path.of(appConfig.getImageOutputDir(), sanitizedName);

            for (int pageIdx = 0; pageIdx < totalPages; pageIdx++) {
                int pageNumber = pageIdx + 1;

                // ========= 提取文本 (带字体信息) =========
                stripper.resetState();
                stripper.setStartPage(pageNumber);
                stripper.setEndPage(pageNumber);
                String extractedText = stripper.getText(document).trim();
                List<LineInfo> lineInfos = stripper.getLineInfos();

                extractedText = cleanExtractedText(extractedText);

                if (extractedText.length() > textThreshold) {
                    // ========= 文本型页面 =========
                    textPageCount++;

                    // 多页时添加页标题 (h2), 内容标题需偏移 +2 以保持层级关系
                    int headingOffset = 0;
                    if (totalPages > 1) {
                        md.heading(2, "第 " + pageNumber + " 页");
                        headingOffset = 2; // 页标题为 h2, 内容标题从 h3 开始
                    }

                    // 结构化处理: 根据字体大小识别标题和列表
                    processStructuredText(extractedText, lineInfos, md, headingOffset);

                } else {
                    // ========= 扫描件页面: OCR =========
                    ocrPageCount++;
                    log.debug("页面 {} 提取文字仅 {} 个字符 (阈值={}), 判定为扫描件, 执行 OCR...",
                            pageNumber, extractedText.length(), textThreshold);

                    if (tesseract == null) {
                        tesseract = createTesseractInstance();
                    }

                    try {
                        BufferedImage pageImage = renderer.renderImageWithDPI(pageIdx, ocrDpi, ImageType.GRAY);
                        pageImage = ImagePreprocessor.preprocessLight(pageImage);
                        String ocrText = tesseract.doOCR(pageImage).trim();

                        if (totalPages > 1) {
                            md.heading(2, "第 " + pageNumber + " 页 (OCR)");
                        }
                        if (!ocrText.isEmpty()) {
                            md.paragraph(ocrText);
                        } else {
                            md.paragraph("(本页 OCR 未识别到有效文字)");
                        }
                    } catch (Exception e) {
                        log.warn("页面 {} OCR 识别失败: {}", pageNumber, e.getMessage());
                        if (totalPages > 1) {
                            md.heading(2, "第 " + pageNumber + " 页");
                        }
                        md.paragraph("(OCR 识别失败: " + e.getMessage() + ")");
                        if (!extractedText.isEmpty()) {
                            md.paragraph(extractedText);
                        }
                    }
                }

                // ========= 提取页面内嵌图片 =========
                List<String> pageImages = extractPageImages(document.getPage(pageIdx), imageDir, pageNumber);
                if (!pageImages.isEmpty()) {
                    for (String imgPath : pageImages) {
                        String webPath = "/images/" + sanitizedName + "/" + Path.of(imgPath).getFileName();
                        md.image("第" + pageNumber + "页图片", webPath);
                        allImages.add(imgPath);
                    }
                }
            }

            log.info("PDF [{}] 处理完成: {} 页文本型, {} 页扫描件(OCR), {} 张图片",
                    fileName, textPageCount, ocrPageCount, allImages.size());
        }

        return new InternalResult(md.build(), allImages);
    }

    // ==================== 结构化文本处理 ====================

    /**
     * 处理结构化文本: 根据字体信息识别标题和列表
     *
     * @param text          提取的文本
     * @param lineInfos     行字体信息
     * @param md            Markdown 构建器
     * @param headingOffset 标题级别偏移量 (多页时需要偏移, 使检测到的标题低于页标题)
     */
    private void processStructuredText(String text, List<LineInfo> lineInfos, MarkdownBuilder md, int headingOffset) {
        String[] lines = text.split("\n");

        // 分析字体大小分布, 确定 "正文" 字号
        float bodyFontSize = determineBodyFontSize(lineInfos);
        // 确定标题字号阈值
        Map<Integer, Float> headingThresholds = determineHeadingThresholds(lineInfos, bodyFontSize);

        log.debug("正文字号: {}, 标题阈值: {}", bodyFontSize, headingThresholds);

        int lineInfoIdx = 0;
        boolean inList = false;
        StringBuilder paragraphBuffer = new StringBuilder();

        for (String line : lines) {
            String trimmedLine = line.trim();

            // 空行: 刷新段落缓冲
            if (trimmedLine.isEmpty()) {
                if (!paragraphBuffer.isEmpty()) {
                    flushParagraph(paragraphBuffer, md, inList);
                    if (inList) {
                        md.endList();
                        inList = false;
                    }
                }
                continue;
            }

            // 获取当前行的字体信息
            LineInfo currentLineInfo = null;
            if (lineInfoIdx < lineInfos.size()) {
                currentLineInfo = lineInfos.get(lineInfoIdx);
                lineInfoIdx++;
            }

            // ===== 检测标题 (基于字号) =====
            if (currentLineInfo != null && currentLineInfo.fontSize > 0) {
                int headingLevel = determineHeadingLevel(currentLineInfo.fontSize, bodyFontSize, headingThresholds);
                if (headingLevel > 0) {
                    // 应用偏移量, 使检测到的标题级别低于页标题
                    headingLevel = Math.min(headingLevel + headingOffset, 6);
                    // 先刷新之前的段落
                    if (!paragraphBuffer.isEmpty()) {
                        flushParagraph(paragraphBuffer, md, inList);
                        if (inList) {
                            md.endList();
                            inList = false;
                        }
                    }
                    md.heading(headingLevel, trimmedLine);
                    continue;
                }
            }

            // ===== 检测无序列表 =====
            Matcher ulMatcher = UNORDERED_LIST_PATTERN.matcher(trimmedLine);
            if (ulMatcher.matches()) {
                if (!paragraphBuffer.isEmpty()) {
                    flushParagraph(paragraphBuffer, md, false);
                }
                inList = true;
                md.listItem(ulMatcher.group(1));
                continue;
            }

            // ===== 检测有序列表 =====
            Matcher olMatcher = ORDERED_LIST_PATTERN.matcher(trimmedLine);
            if (olMatcher.matches()) {
                if (!paragraphBuffer.isEmpty()) {
                    flushParagraph(paragraphBuffer, md, false);
                }
                inList = true;
                int num = 1;
                try {
                    num = Integer.parseInt(olMatcher.group(1));
                } catch (NumberFormatException e) {
                    // 非数字序号
                }
                md.orderedListItem(num, olMatcher.group(2));
                continue;
            }

            // ===== 普通文本行 =====
            if (inList) {
                md.endList();
                inList = false;
            }

            // 检查是否包含数学符号, 尝试转换
            String processedLine = processMathInLine(trimmedLine);

            if (!paragraphBuffer.isEmpty()) {
                paragraphBuffer.append(" ");
            }
            paragraphBuffer.append(processedLine);
        }

        // 刷新最后的内容
        if (!paragraphBuffer.isEmpty()) {
            flushParagraph(paragraphBuffer, md, inList);
        }
        if (inList) {
            md.endList();
        }
    }

    /**
     * 刷新段落缓冲区
     */
    private void flushParagraph(StringBuilder buffer, MarkdownBuilder md, boolean skipEndList) {
        String text = buffer.toString().trim();
        if (!text.isEmpty()) {
            md.paragraph(text);
        }
        buffer.setLength(0);
    }

    /**
     * 确定正文字号 (出现频率最高的字号)
     */
    private float determineBodyFontSize(List<LineInfo> lineInfos) {
        if (lineInfos.isEmpty()) return 12.0f;

        // 统计字号频率, 四舍五入到 0.5pt
        Map<Float, Integer> fontSizeFreq = new HashMap<>();
        for (LineInfo info : lineInfos) {
            if (info.fontSize > 0) {
                float rounded = Math.round(info.fontSize * 2) / 2.0f;
                fontSizeFreq.merge(rounded, 1, Integer::sum);
            }
        }

        if (fontSizeFreq.isEmpty()) return 12.0f;

        // 返回出现次数最多的字号
        return fontSizeFreq.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse(12.0f);
    }

    /**
     * 确定标题字号阈值
     * 根据文档中出现的不同字号, 从大到小映射为 h1~h6
     */
    private Map<Integer, Float> determineHeadingThresholds(List<LineInfo> lineInfos, float bodyFontSize) {
        Map<Integer, Float> thresholds = new HashMap<>();

        // 收集所有比正文大的字号
        Set<Float> largeFontSizes = lineInfos.stream()
                .map(info -> Math.round(info.fontSize * 2) / 2.0f)
                .filter(size -> size > bodyFontSize + 0.5f) // 至少比正文大 0.5pt
                .collect(Collectors.toCollection(TreeSet::new));

        if (largeFontSizes.isEmpty()) return thresholds;

        // 从大到小排列, 映射为 h1, h2, h3...
        List<Float> sortedSizes = new ArrayList<>(largeFontSizes);
        sortedSizes.sort(Collections.reverseOrder());

        for (int i = 0; i < Math.min(sortedSizes.size(), 4); i++) {
            thresholds.put(i + 1, sortedSizes.get(i));
        }

        return thresholds;
    }

    /**
     * 根据字号确定标题级别
     */
    private int determineHeadingLevel(float fontSize, float bodyFontSize, Map<Integer, Float> thresholds) {
        if (fontSize <= bodyFontSize + 0.5f) return 0; // 不是标题

        float rounded = Math.round(fontSize * 2) / 2.0f;

        for (Map.Entry<Integer, Float> entry : thresholds.entrySet()) {
            if (Math.abs(rounded - entry.getValue()) < 0.3f) {
                return entry.getKey();
            }
        }

        // 如果不在已知阈值中, 根据比例估算
        float ratio = fontSize / bodyFontSize;
        if (ratio > 2.0f) return 1;
        if (ratio > 1.6f) return 2;
        if (ratio > 1.3f) return 3;
        if (ratio > 1.1f) return 4;
        return 0;
    }

    // ==================== 数学符号处理 ====================

    /**
     * 处理行中的数学符号
     */
    private String processMathInLine(String line) {
        if (!MATH_UNICODE_PATTERN.matcher(line).find()) {
            return line;
        }

        // 尝试将常见的数学 Unicode 符号转换为 LaTeX
        StringBuilder result = new StringBuilder();
        boolean inMathContext = false;
        StringBuilder mathBuffer = new StringBuilder();

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            String latexMapping = mapMathCharToLatex(c);

            if (latexMapping != null) {
                if (!inMathContext) {
                    inMathContext = true;
                    mathBuffer.setLength(0);
                }
                mathBuffer.append(latexMapping);
            } else {
                if (inMathContext) {
                    // 如果当前字符是数字、字母、空格、运算符等, 可能还在公式中
                    if (isMathContinuation(c)) {
                        mathBuffer.append(c);
                    } else {
                        // 结束数学区域
                        result.append("$").append(mathBuffer).append("$");
                        inMathContext = false;
                        result.append(c);
                    }
                } else {
                    result.append(c);
                }
            }
        }

        if (inMathContext) {
            result.append("$").append(mathBuffer).append("$");
        }

        return result.toString();
    }

    private boolean isMathContinuation(char c) {
        return Character.isDigit(c) || Character.isLetter(c) ||
                c == ' ' || c == '+' || c == '-' || c == '=' ||
                c == '(' || c == ')' || c == '[' || c == ']' ||
                c == '{' || c == '}' || c == ',' || c == '.' ||
                c == '/' || c == '^' || c == '_' || c == '!';
    }

    private String mapMathCharToLatex(char c) {
        return switch (c) {
            case 'α' -> "\\alpha ";
            case 'β' -> "\\beta ";
            case 'γ' -> "\\gamma ";
            case 'δ' -> "\\delta ";
            case 'ε' -> "\\epsilon ";
            case 'ζ' -> "\\zeta ";
            case 'η' -> "\\eta ";
            case 'θ' -> "\\theta ";
            case 'λ' -> "\\lambda ";
            case 'μ' -> "\\mu ";
            case 'π' -> "\\pi ";
            case 'ρ' -> "\\rho ";
            case 'σ' -> "\\sigma ";
            case 'τ' -> "\\tau ";
            case 'φ' -> "\\phi ";
            case 'ω' -> "\\omega ";
            case 'Γ' -> "\\Gamma ";
            case 'Δ' -> "\\Delta ";
            case 'Σ' -> "\\Sigma ";
            case 'Π' -> "\\Pi ";
            case 'Ω' -> "\\Omega ";
            case '∑' -> "\\sum ";
            case '∏' -> "\\prod ";
            case '∫' -> "\\int ";
            case '∂' -> "\\partial ";
            case '∇' -> "\\nabla ";
            case '√' -> "\\sqrt ";
            case '∞' -> "\\infty ";
            case '≤' -> "\\leq ";
            case '≥' -> "\\geq ";
            case '≠' -> "\\neq ";
            case '≈' -> "\\approx ";
            case '≡' -> "\\equiv ";
            case '±' -> "\\pm ";
            case '×' -> "\\times ";
            case '÷' -> "\\div ";
            case '·' -> "\\cdot ";
            case '∈' -> "\\in ";
            case '∉' -> "\\notin ";
            case '⊂' -> "\\subset ";
            case '⊃' -> "\\supset ";
            case '∪' -> "\\cup ";
            case '∩' -> "\\cap ";
            case '∅' -> "\\emptyset ";
            case '∀' -> "\\forall ";
            case '∃' -> "\\exists ";
            case '→' -> "\\rightarrow ";
            case '←' -> "\\leftarrow ";
            case '⇒' -> "\\Rightarrow ";
            case '⇔' -> "\\Leftrightarrow ";
            default -> null;
        };
    }

    // ==================== 图片提取 ====================

    /**
     * 提取 PDF 页面中的内嵌图片
     */
    private List<String> extractPageImages(PDPage page, Path imageDir, int pageNumber) {
        List<String> imagePaths = new ArrayList<>();
        try {
            PDResources resources = page.getResources();
            if (resources == null) return imagePaths;

            Files.createDirectories(imageDir);

            int imageIndex = 0;
            for (COSName name : resources.getXObjectNames()) {
                try {
                    PDXObject xObject = resources.getXObject(name);
                    if (xObject instanceof PDImageXObject imageObj) {
                        imageIndex++;

                        // 过滤太小的图片 (可能是装饰元素)
                        BufferedImage bImage = imageObj.getImage();
                        if (bImage.getWidth() < 50 || bImage.getHeight() < 50) {
                            continue;
                        }

                        String suffix = imageObj.getSuffix();
                        if (suffix == null || suffix.isEmpty()) suffix = "png";

                        String imageName = "page" + pageNumber + "_image_" + imageIndex + "." + suffix;
                        Path imagePath = imageDir.resolve(imageName);
                        ImageIO.write(bImage, suffix.equals("jpg") ? "jpeg" : suffix, imagePath.toFile());
                        imagePaths.add(imagePath.toString());
                    }
                } catch (Exception e) {
                    log.debug("提取页面 {} 的图片 {} 失败: {}", pageNumber, name.getName(), e.getMessage());
                }
            }
        } catch (Exception e) {
            log.debug("提取页面 {} 图片失败: {}", pageNumber, e.getMessage());
        }
        return imagePaths;
    }

    // ==================== 自定义 PDFTextStripper ====================

    /**
     * 增强的 PDFTextStripper, 在提取文本的同时收集每行的字体信息
     */
    private static class StructuredTextStripper extends PDFTextStripper {

        private final List<LineInfo> lineInfos = new ArrayList<>();
        private float currentMaxFontSize = 0;
        private float currentMinX = Float.MAX_VALUE;
        private boolean currentIsBold = false;
        private String currentFontName = "";
        private boolean lineHasContent = false;

        public StructuredTextStripper() throws IOException {
            super();
        }

        @Override
        protected void writeString(String text, List<TextPosition> textPositions) throws IOException {
            if (textPositions != null && !textPositions.isEmpty()) {
                for (TextPosition tp : textPositions) {
                    float fs = tp.getFontSizeInPt();
                    if (fs > currentMaxFontSize) {
                        currentMaxFontSize = fs;
                        try {
                            currentFontName = tp.getFont().getName();
                        } catch (Exception e) {
                            currentFontName = "";
                        }
                    }
                    if (tp.getX() < currentMinX) {
                        currentMinX = tp.getX();
                    }
                    try {
                        String fontName = tp.getFont().getName();
                        if (fontName != null && fontName.toLowerCase().contains("bold")) {
                            currentIsBold = true;
                        }
                    } catch (Exception e) {
                        // 忽略
                    }
                }
                lineHasContent = true;
            }
            super.writeString(text, textPositions);
        }

        @Override
        protected void writeLineSeparator() throws IOException {
            if (lineHasContent) {
                lineInfos.add(new LineInfo(currentMaxFontSize, currentMinX, currentIsBold, currentFontName));
                resetLineState();
            }
            super.writeLineSeparator();
        }

        @Override
        protected void writeParagraphEnd() throws IOException {
            if (lineHasContent) {
                lineInfos.add(new LineInfo(currentMaxFontSize, currentMinX, currentIsBold, currentFontName));
                resetLineState();
            }
            super.writeParagraphEnd();
        }

        private void resetLineState() {
            currentMaxFontSize = 0;
            currentMinX = Float.MAX_VALUE;
            currentIsBold = false;
            currentFontName = "";
            lineHasContent = false;
        }

        /**
         * 重置所有状态 (每页开始前调用)
         */
        public void resetState() {
            lineInfos.clear();
            resetLineState();
        }

        /**
         * 获取收集到的行字体信息
         */
        public List<LineInfo> getLineInfos() {
            // 刷新最后一行
            if (lineHasContent) {
                lineInfos.add(new LineInfo(currentMaxFontSize, currentMinX, currentIsBold, currentFontName));
                resetLineState();
            }
            return new ArrayList<>(lineInfos);
        }
    }

    // ==================== 工具方法 ====================

    /**
     * 清理提取的文本
     */
    private String cleanExtractedText(String text) {
        if (text == null || text.isEmpty()) return "";

        // 去除不可见控制字符 (保留换行符和空格)
        text = text.replaceAll("[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F]", "");

        // 修复行尾连字符断词
        text = text.replaceAll("-\\s*\\n\\s*", "");

        // 合并 3 个及以上的连续换行为 2 个
        text = text.replaceAll("\\n{3,}", "\n\n");

        return text.trim();
    }

    /**
     * 创建 Tesseract OCR 实例
     */
    private Tesseract createTesseractInstance() {
        Tesseract tesseract = new Tesseract();
        tesseract.setDatapath(appConfig.getTesseract().getDataPath());
        tesseract.setLanguage(appConfig.getTesseract().getLanguage());
        tesseract.setOcrEngineMode(1);
        tesseract.setPageSegMode(3);
        tesseract.setTessVariable("preserve_interword_spaces", "1");
        return tesseract;
    }

    private String sanitizeFileName(String fileName) {
        return fileName.replaceAll("[^a-zA-Z0-9._\\-\\u4e00-\\u9fa5]", "_");
    }
}
