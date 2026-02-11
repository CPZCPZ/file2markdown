package com.yys.file2markdown.converter.util;

import java.util.List;

/**
 * Markdown 构建工具类
 * <p>
 * 提供流式 API，方便各转换器构建 Markdown 文本。
 * </p>
 */
public class MarkdownBuilder {

    private final StringBuilder sb = new StringBuilder();

    /**
     * 添加标题
     *
     * @param level 标题级别 (1-6)
     * @param text  标题文本
     */
    public MarkdownBuilder heading(int level, String text) {
        if (text == null || text.isBlank()) return this;
        level = Math.max(1, Math.min(6, level));
        sb.append("#".repeat(level)).append(" ").append(text.trim()).append("\n\n");
        return this;
    }

    /**
     * 添加段落
     */
    public MarkdownBuilder paragraph(String text) {
        if (text == null || text.isBlank()) return this;
        sb.append(text.trim()).append("\n\n");
        return this;
    }

    /**
     * 添加原始文本(不自动添加空行)
     */
    public MarkdownBuilder raw(String text) {
        if (text == null) return this;
        sb.append(text);
        return this;
    }

    /**
     * 添加换行
     */
    public MarkdownBuilder newLine() {
        sb.append("\n");
        return this;
    }

    /**
     * 添加 Markdown 表格
     *
     * @param headers 表头
     * @param rows    数据行
     */
    public MarkdownBuilder table(List<String> headers, List<List<String>> rows) {
        if (headers == null || headers.isEmpty()) return this;

        // 表头
        sb.append("| ").append(String.join(" | ", headers)).append(" |\n");
        // 分隔线
        sb.append("| ").append(String.join(" | ", headers.stream().map(h -> "---").toList())).append(" |\n");
        // 数据行
        if (rows != null) {
            for (List<String> row : rows) {
                // 补齐列数
                while (row.size() < headers.size()) {
                    row.add("");
                }
                sb.append("| ").append(String.join(" | ", row)).append(" |\n");
            }
        }
        sb.append("\n");
        return this;
    }

    /**
     * 直接添加已格式化的 Markdown 表格文本
     */
    public MarkdownBuilder tableRaw(String tableMarkdown) {
        if (tableMarkdown == null || tableMarkdown.isBlank()) return this;
        sb.append(tableMarkdown.trim()).append("\n\n");
        return this;
    }

    /**
     * 添加图片引用
     */
    public MarkdownBuilder image(String altText, String path) {
        if (path == null || path.isBlank()) return this;
        sb.append("![").append(altText != null ? altText : "图片").append("](").append(path).append(")\n\n");
        return this;
    }

    /**
     * 添加超链接
     */
    public MarkdownBuilder link(String text, String url) {
        if (url == null || url.isBlank()) return this;
        sb.append("[").append(text != null ? text : url).append("](").append(url).append(")");
        return this;
    }

    /**
     * 添加代码块
     */
    public MarkdownBuilder codeBlock(String language, String code) {
        if (code == null || code.isBlank()) return this;
        sb.append("```").append(language != null ? language : "").append("\n");
        sb.append(code.trim()).append("\n");
        sb.append("```\n\n");
        return this;
    }

    /**
     * 添加分隔线
     */
    public MarkdownBuilder separator() {
        sb.append("\n---\n\n");
        return this;
    }

    /**
     * 添加无序列表项
     */
    public MarkdownBuilder listItem(String text) {
        if (text == null || text.isBlank()) return this;
        sb.append("- ").append(text.trim()).append("\n");
        return this;
    }

    /**
     * 添加带缩进的无序列表项
     *
     * @param indent 缩进级别 (0-based, 每级 2 空格)
     * @param text   列表文本
     */
    public MarkdownBuilder listItem(int indent, String text) {
        if (text == null || text.isBlank()) return this;
        sb.append("  ".repeat(Math.max(0, indent))).append("- ").append(text.trim()).append("\n");
        return this;
    }

    /**
     * 添加有序列表项
     *
     * @param number 序号
     * @param text   列表文本
     */
    public MarkdownBuilder orderedListItem(int number, String text) {
        if (text == null || text.isBlank()) return this;
        sb.append(number).append(". ").append(text.trim()).append("\n");
        return this;
    }

    /**
     * 添加带缩进的有序列表项
     *
     * @param indent 缩进级别 (0-based, 每级 3 空格)
     * @param number 序号
     * @param text   列表文本
     */
    public MarkdownBuilder orderedListItem(int indent, int number, String text) {
        if (text == null || text.isBlank()) return this;
        sb.append("   ".repeat(Math.max(0, indent))).append(number).append(". ").append(text.trim()).append("\n");
        return this;
    }

    /**
     * 结束列表 (在列表后添加一个空行)
     */
    public MarkdownBuilder endList() {
        sb.append("\n");
        return this;
    }

    /**
     * 添加行内数学公式 (LaTeX)
     */
    public MarkdownBuilder inlineMath(String latex) {
        if (latex == null || latex.isBlank()) return this;
        sb.append("$").append(latex.trim()).append("$");
        return this;
    }

    /**
     * 添加块级数学公式 (LaTeX)
     */
    public MarkdownBuilder displayMath(String latex) {
        if (latex == null || latex.isBlank()) return this;
        sb.append("\n$$\n").append(latex.trim()).append("\n$$\n\n");
        return this;
    }

    /**
     * 添加引用
     */
    public MarkdownBuilder blockquote(String text) {
        if (text == null || text.isBlank()) return this;
        for (String line : text.split("\n")) {
            sb.append("> ").append(line).append("\n");
        }
        sb.append("\n");
        return this;
    }

    /**
     * 添加粗体文本
     */
    public MarkdownBuilder bold(String text) {
        if (text == null || text.isBlank()) return this;
        sb.append("**").append(text.trim()).append("**");
        return this;
    }

    /**
     * 添加图片占位符 (用于无法直接嵌入的图片)
     *
     * @param altText  描述
     * @param fileName 图片文件名
     */
    public MarkdownBuilder imagePlaceholder(String altText, String fileName) {
        sb.append("\n<!-- 图片: ").append(altText != null ? altText : "").append(" -->\n");
        sb.append("![").append(altText != null ? altText : "图片").append("](")
                .append(fileName != null ? fileName : "image").append(")\n\n");
        return this;
    }

    /**
     * 构建最终的 Markdown 字符串
     */
    public String build() {
        return sb.toString().trim() + "\n";
    }

    @Override
    public String toString() {
        return build();
    }
}

