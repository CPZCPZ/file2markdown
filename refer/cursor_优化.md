# Document type conversion optimizations
_Exported on 2026/2/12 at GMT+8 13:41:29 from Cursor (2.2.42)_

---

**User**

在这个将常用的文档类型转为markdown类型文件的前后端项目中，我测试了一些示例文档进行解析处理，发现一些问题可以优化的地方：1.doc/docx、xls/xlsx、PPT/PPTx类型的文件前端不支持预览；2. PDF在解析的时候现在虽然可以将相关的文本内容提取出来，顺序也和阅读顺序一致，但是我发现原来PDF文档中的层次结构没有了，比如在PDF中有小标题、有正文、正文中可能有一些小序号等这种形式的时候能保持原来的结构层次吗？如果这种不太好做或者特别复杂的话就不用弄了，或者可以参照现有的比较成熟的方案来做【这种文档层次结构对其他类型的文件也有同样的需求，如果原文档中有一定的层次结构，那转换为markdown后也尽可能保持同样的层次结构】；3. pdf中或者word等类型的文件中如果有数学公式，我看目前的转换效果是直接转成了文字，但是数学公式和原来的相差甚远，能在转换过程中将其转换为latex公式以在markdown中更好的保留公式吗；4.pdf或者word等类型的文档如果检测到中间插入了一个图片，转换后的markdown文档中能在其原来所在位置插入图片预留位置占位符吗，或者转为markdown之后也能将图片插入到markdown文档中，尽可能和原文档保持一致；
请你帮我完成上述优化

---

**Cursor**

让我先全面了解项目结构和现有代码。

Now I have a comprehensive understanding of the project. Let me create a task plan and start implementing.

```java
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


```

Now let me create the OMML to LaTeX converter:

```java
package com.yys.file2markdown.converter.util;

import lombok.extern.slf4j.Slf4j;
import org.w3c.dom.*;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Office Math Markup Language (OMML) → LaTeX 转换器
 * <p>
 * 将 DOCX 中的数学公式 (OMML XML) 转换为 LaTeX 格式,
 * 以便在 Markdown 中使用 $ ... $ 或 $$ ... $$ 表示。
 * </p>
 * <p>
 * 支持的 OMML 元素:
 * - m:r (run: 文本)
 * - m:f (fraction: 分数)
 * - m:rad (radical: 根号)
 * - m:sSup (superscript: 上标)
 * - m:sSub (subscript: 下标)
 * - m:sSubSup (sub-superscript: 上下标)
 * - m:nary (n-ary: 求和/积分等)
 * - m:d (delimiter: 括号)
 * - m:func (function: 函数如sin/cos)
 * - m:acc (accent: 上方符号如向量箭头)
 * - m:bar (bar: 上横线/下横线)
 * - m:m (matrix: 矩阵)
 * - m:eqArr (equation array: 方程组)
 * - m:limLow (lower limit)
 * - m:limUpp (upper limit)
 * - m:groupChr (group character)
 * - m:borderBox (border box)
 * </p>
 */
@Slf4j
public class OmmlToLatexConverter {

    private static final String MATH_NS = "http://schemas.openxmlformats.org/officeDocument/2006/math";

    /**
     * 将 OMML XML 字符串转换为 LaTeX 字符串
     *
     * @param ommlXml OMML XML 片段 (如 <m:oMath>...</m:oMath>)
     * @return LaTeX 字符串
     */
    public static String convert(String ommlXml) {
        if (ommlXml == null || ommlXml.isBlank()) return "";

        try {
            // 添加命名空间声明以便解析
            String wrappedXml = ommlXml;
            if (!ommlXml.contains("xmlns:m=")) {
                wrappedXml = ommlXml.replaceFirst("<m:", "<m:").replace(
                        "<m:", "<m:").replaceFirst(
                        "(<m:\\w+)",
                        "$1 xmlns:m=\"" + MATH_NS + "\"");
                // 更可靠的方式: 包裹在一个根元素中
                wrappedXml = "<root xmlns:m=\"" + MATH_NS + "\">" + ommlXml + "</root>";
            }

            var factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            var builder = factory.newDocumentBuilder();
            var doc = builder.parse(new ByteArrayInputStream(wrappedXml.getBytes(StandardCharsets.UTF_8)));

            StringBuilder latex = new StringBuilder();
            processNode(doc.getDocumentElement(), latex);

            return latex.toString().trim();

        } catch (Exception e) {
            log.debug("OMML 转 LaTeX 失败, 回退为纯文本提取: {}", e.getMessage());
            // 回退: 提取纯文本
            return extractPlainText(ommlXml);
        }
    }

    /**
     * 递归处理 DOM 节点
     */
    private static void processNode(Node node, StringBuilder latex) {
        if (node.getNodeType() == Node.TEXT_NODE) {
            String text = node.getTextContent().trim();
            if (!text.isEmpty()) {
                latex.append(text);
            }
            return;
        }

        if (node.getNodeType() != Node.ELEMENT_NODE) return;

        Element elem = (Element) node;
        String localName = elem.getLocalName();
        if (localName == null) localName = elem.getNodeName();

        // 去除命名空间前缀
        if (localName.contains(":")) {
            localName = localName.substring(localName.indexOf(':') + 1);
        }

        switch (localName) {
            case "oMathPara" -> processChildren(elem, latex);
            case "oMath" -> processChildren(elem, latex);
            case "r" -> processRun(elem, latex);
            case "f" -> processFraction(elem, latex);
            case "rad" -> processRadical(elem, latex);
            case "sSup" -> processSuperscript(elem, latex);
            case "sSub" -> processSubscript(elem, latex);
            case "sSubSup" -> processSubSuperscript(elem, latex);
            case "nary" -> processNary(elem, latex);
            case "d" -> processDelimiter(elem, latex);
            case "func" -> processFunction(elem, latex);
            case "acc" -> processAccent(elem, latex);
            case "bar" -> processBar(elem, latex);
            case "m" -> processMatrix(elem, latex);
            case "eqArr" -> processEquationArray(elem, latex);
            case "limLow" -> processLimLow(elem, latex);
            case "limUpp" -> processLimUpp(elem, latex);
            case "groupChr" -> processGroupChar(elem, latex);
            case "borderBox" -> processBorderBox(elem, latex);
            case "box" -> processBox(elem, latex);
            case "root" -> processChildren(elem, latex);
            case "e", "num", "den", "deg", "sub", "sup", "lim" ->
                    processChildren(elem, latex);
            default -> {
                // 对未知元素, 尝试递归处理子节点
                processChildren(elem, latex);
            }
        }
    }

    /**
     * 处理所有子节点
     */
    private static void processChildren(Element elem, StringBuilder latex) {
        NodeList children = elem.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            processNode(children.item(i), latex);
        }
    }

    /**
     * 处理 m:r (数学文本 run)
     */
    private static void processRun(Element elem, StringBuilder latex) {
        // 获取 m:t 文本内容
        String text = getChildText(elem, "t");
        if (text.isEmpty()) return;

        // 检查 m:rPr (run properties) 中的 m:sty (style)
        Element rPr = getFirstChild(elem, "rPr");
        String style = null;
        if (rPr != null) {
            Element sty = getFirstChild(rPr, "sty");
            if (sty != null) {
                style = sty.getAttributeNS(MATH_NS, "val");
                if (style == null || style.isEmpty()) {
                    style = sty.getAttribute("m:val");
                }
            }
        }

        // 根据样式和内容进行转换
        text = convertMathText(text, style);
        latex.append(text);
    }

    /**
     * 将数学文本转换为 LaTeX
     */
    private static String convertMathText(String text, String style) {
        // 将特殊 Unicode 数学字符映射为 LaTeX 命令
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            String mapped = mapCharToLatex(c);
            if (mapped != null) {
                result.append(mapped);
            } else {
                // 普通字母: 如果是函数名/多字母标识符, 使用 \mathrm
                if ("p".equals(style) && Character.isLetter(c)) {
                    result.append("\\mathrm{").append(c).append("}");
                } else {
                    result.append(c);
                }
            }
        }
        return result.toString();
    }

    /**
     * 将 Unicode 数学字符映射为 LaTeX 命令
     */
    private static String mapCharToLatex(char c) {
        return switch (c) {
            // 希腊字母
            case 'α' -> "\\alpha ";
            case 'β' -> "\\beta ";
            case 'γ' -> "\\gamma ";
            case 'δ' -> "\\delta ";
            case 'ε' -> "\\epsilon ";
            case 'ζ' -> "\\zeta ";
            case 'η' -> "\\eta ";
            case 'θ' -> "\\theta ";
            case 'ι' -> "\\iota ";
            case 'κ' -> "\\kappa ";
            case 'λ' -> "\\lambda ";
            case 'μ' -> "\\mu ";
            case 'ν' -> "\\nu ";
            case 'ξ' -> "\\xi ";
            case 'π' -> "\\pi ";
            case 'ρ' -> "\\rho ";
            case 'σ' -> "\\sigma ";
            case 'τ' -> "\\tau ";
            case 'υ' -> "\\upsilon ";
            case 'φ' -> "\\phi ";
            case 'χ' -> "\\chi ";
            case 'ψ' -> "\\psi ";
            case 'ω' -> "\\omega ";
            case 'Γ' -> "\\Gamma ";
            case 'Δ' -> "\\Delta ";
            case 'Θ' -> "\\Theta ";
            case 'Λ' -> "\\Lambda ";
            case 'Ξ' -> "\\Xi ";
            case 'Π' -> "\\Pi ";
            case 'Σ' -> "\\Sigma ";
            case 'Φ' -> "\\Phi ";
            case 'Ψ' -> "\\Psi ";
            case 'Ω' -> "\\Omega ";
            // 运算符
            case '×' -> "\\times ";
            case '÷' -> "\\div ";
            case '±' -> "\\pm ";
            case '∓' -> "\\mp ";
            case '·' -> "\\cdot ";
            case '∗' -> "\\ast ";
            case '∘' -> "\\circ ";
            case '⊕' -> "\\oplus ";
            case '⊗' -> "\\otimes ";
            // 关系符
            case '≤' -> "\\leq ";
            case '≥' -> "\\geq ";
            case '≠' -> "\\neq ";
            case '≈' -> "\\approx ";
            case '≡' -> "\\equiv ";
            case '∼' -> "\\sim ";
            case '≅' -> "\\cong ";
            case '∝' -> "\\propto ";
            case '≪' -> "\\ll ";
            case '≫' -> "\\gg ";
            case '⊂' -> "\\subset ";
            case '⊃' -> "\\supset ";
            case '⊆' -> "\\subseteq ";
            case '⊇' -> "\\supseteq ";
            case '∈' -> "\\in ";
            case '∉' -> "\\notin ";
            case '∋' -> "\\ni ";
            // 集合/逻辑
            case '∪' -> "\\cup ";
            case '∩' -> "\\cap ";
            case '∅' -> "\\emptyset ";
            case '∧' -> "\\wedge ";
            case '∨' -> "\\vee ";
            case '¬' -> "\\neg ";
            case '∀' -> "\\forall ";
            case '∃' -> "\\exists ";
            // 大运算符
            case '∑' -> "\\sum ";
            case '∏' -> "\\prod ";
            case '∫' -> "\\int ";
            case '∬' -> "\\iint ";
            case '∭' -> "\\iiint ";
            case '∮' -> "\\oint ";
            // 箭头
            case '→' -> "\\rightarrow ";
            case '←' -> "\\leftarrow ";
            case '↔' -> "\\leftrightarrow ";
            case '⇒' -> "\\Rightarrow ";
            case '⇐' -> "\\Leftarrow ";
            case '⇔' -> "\\Leftrightarrow ";
            case '↦' -> "\\mapsto ";
            // 其他
            case '∞' -> "\\infty ";
            case '∂' -> "\\partial ";
            case '∇' -> "\\nabla ";
            case '√' -> "\\sqrt ";
            case '…' -> "\\ldots ";
            case '⋯' -> "\\cdots ";
            case '⋮' -> "\\vdots ";
            case '⋱' -> "\\ddots ";
            case 'ℝ' -> "\\mathbb{R} ";
            case 'ℤ' -> "\\mathbb{Z} ";
            case 'ℕ' -> "\\mathbb{N} ";
            case 'ℚ' -> "\\mathbb{Q} ";
            case 'ℂ' -> "\\mathbb{C} ";
            default -> null;
        };
    }

    /**
     * 处理 m:f (分数)
     */
    private static void processFraction(Element elem, StringBuilder latex) {
        String num = processChildToString(elem, "num");
        String den = processChildToString(elem, "den");
        latex.append("\\frac{").append(num).append("}{").append(den).append("}");
    }

    /**
     * 处理 m:rad (根号)
     */
    private static void processRadical(Element elem, StringBuilder latex) {
        String deg = processChildToString(elem, "deg");
        String base = processChildToString(elem, "e");

        if (deg.isEmpty() || "2".equals(deg.trim())) {
            latex.append("\\sqrt{").append(base).append("}");
        } else {
            latex.append("\\sqrt[").append(deg).append("]{").append(base).append("}");
        }
    }

    /**
     * 处理 m:sSup (上标)
     */
    private static void processSuperscript(Element elem, StringBuilder latex) {
        String base = processChildToString(elem, "e");
        String sup = processChildToString(elem, "sup");
        latex.append("{").append(base).append("}^{").append(sup).append("}");
    }

    /**
     * 处理 m:sSub (下标)
     */
    private static void processSubscript(Element elem, StringBuilder latex) {
        String base = processChildToString(elem, "e");
        String sub = processChildToString(elem, "sub");
        latex.append("{").append(base).append("}_{").append(sub).append("}");
    }

    /**
     * 处理 m:sSubSup (上下标)
     */
    private static void processSubSuperscript(Element elem, StringBuilder latex) {
        String base = processChildToString(elem, "e");
        String sub = processChildToString(elem, "sub");
        String sup = processChildToString(elem, "sup");
        latex.append("{").append(base).append("}_{").append(sub).append("}^{").append(sup).append("}");
    }

    /**
     * 处理 m:nary (N-ary 运算: 求和、积分等)
     */
    private static void processNary(Element elem, StringBuilder latex) {
        // 获取运算符字符
        Element naryPr = getFirstChild(elem, "naryPr");
        String chr = "∫"; // 默认积分
        boolean subHide = false;
        boolean supHide = false;

        if (naryPr != null) {
            Element chrElem = getFirstChild(naryPr, "chr");
            if (chrElem != null) {
                String val = chrElem.getAttributeNS(MATH_NS, "val");
                if (val == null || val.isEmpty()) val = chrElem.getAttribute("m:val");
                if (val != null && !val.isEmpty()) chr = val;
            }
            Element subHideElem = getFirstChild(naryPr, "subHide");
            if (subHideElem != null) {
                String val = subHideElem.getAttributeNS(MATH_NS, "val");
                if (val == null || val.isEmpty()) val = subHideElem.getAttribute("m:val");
                subHide = "1".equals(val) || "true".equals(val) || "on".equals(val);
            }
            Element supHideElem = getFirstChild(naryPr, "supHide");
            if (supHideElem != null) {
                String val = supHideElem.getAttributeNS(MATH_NS, "val");
                if (val == null || val.isEmpty()) val = supHideElem.getAttribute("m:val");
                supHide = "1".equals(val) || "true".equals(val) || "on".equals(val);
            }
        }

        // 映射运算符
        String latexOp = mapNaryOperator(chr);
        latex.append(latexOp);

        // 下限
        if (!subHide) {
            String sub = processChildToString(elem, "sub");
            if (!sub.isEmpty()) {
                latex.append("_{").append(sub).append("}");
            }
        }

        // 上限
        if (!supHide) {
            String sup = processChildToString(elem, "sup");
            if (!sup.isEmpty()) {
                latex.append("^{").append(sup).append("}");
            }
        }

        // 被运算表达式
        String base = processChildToString(elem, "e");
        latex.append("{").append(base).append("}");
    }

    private static String mapNaryOperator(String chr) {
        if (chr == null || chr.isEmpty()) return "\\int ";
        char c = chr.charAt(0);
        return switch (c) {
            case '∑' -> "\\sum ";
            case '∏' -> "\\prod ";
            case '∫' -> "\\int ";
            case '∬' -> "\\iint ";
            case '∭' -> "\\iiint ";
            case '∮' -> "\\oint ";
            case '⋃' -> "\\bigcup ";
            case '⋂' -> "\\bigcap ";
            case '⋁' -> "\\bigvee ";
            case '⋀' -> "\\bigwedge ";
            default -> mapCharToLatex(c) != null ? mapCharToLatex(c) : String.valueOf(c);
        };
    }

    /**
     * 处理 m:d (分隔符/括号)
     */
    private static void processDelimiter(Element elem, StringBuilder latex) {
        // 获取开闭分隔符
        String begChr = "(";
        String endChr = ")";
        String sepChr = "|"; // 默认分隔符

        Element dPr = getFirstChild(elem, "dPr");
        if (dPr != null) {
            Element beg = getFirstChild(dPr, "begChr");
            if (beg != null) {
                String val = getAttrVal(beg);
                if (val != null) begChr = val;
            }
            Element end = getFirstChild(dPr, "endChr");
            if (end != null) {
                String val = getAttrVal(end);
                if (val != null) endChr = val;
            }
            Element sep = getFirstChild(dPr, "sepChr");
            if (sep != null) {
                String val = getAttrVal(sep);
                if (val != null) sepChr = val;
            }
        }

        // 转换分隔符为 LaTeX
        String latexBeg = mapDelimiter(begChr);
        String latexEnd = mapDelimiter(endChr);

        latex.append("\\left").append(latexBeg);

        // 处理内部元素 (可能有多个 e, 用分隔符连接)
        List<Element> eList = getChildren(elem, "e");
        for (int i = 0; i < eList.size(); i++) {
            if (i > 0) {
                latex.append(" ").append(mapDelimiterSep(sepChr)).append(" ");
            }
            StringBuilder inner = new StringBuilder();
            processChildren(eList.get(i), inner);
            latex.append(inner);
        }

        latex.append("\\right").append(latexEnd);
    }

    private static String mapDelimiter(String d) {
        if (d == null || d.isEmpty()) return ".";
        return switch (d) {
            case "(", "（" -> "(";
            case ")", "）" -> ")";
            case "[", "【" -> "[";
            case "]", "】" -> "]";
            case "{" -> "\\{";
            case "}" -> "\\}";
            case "|" -> "|";
            case "‖", "||" -> "\\|";
            case "⟨", "〈" -> "\\langle ";
            case "⟩", "〉" -> "\\rangle ";
            case "⌈" -> "\\lceil ";
            case "⌉" -> "\\rceil ";
            case "⌊" -> "\\lfloor ";
            case "⌋" -> "\\rfloor ";
            default -> d;
        };
    }

    private static String mapDelimiterSep(String sep) {
        if ("|".equals(sep)) return "\\mid";
        return sep;
    }

    /**
     * 处理 m:func (函数: sin, cos, log 等)
     */
    private static void processFunction(Element elem, StringBuilder latex) {
        // 函数名
        Element fName = getFirstChild(elem, "fName");
        String funcName = "";
        if (fName != null) {
            StringBuilder nameBuilder = new StringBuilder();
            processChildren(fName, nameBuilder);
            funcName = nameBuilder.toString().trim();
        }

        // 检查是否是已知的数学函数
        String knownFunc = mapKnownFunction(funcName);
        if (knownFunc != null) {
            latex.append(knownFunc);
        } else {
            latex.append("\\operatorname{").append(funcName).append("}");
        }

        // 函数参数
        String arg = processChildToString(elem, "e");
        latex.append("{").append(arg).append("}");
    }

    private static String mapKnownFunction(String name) {
        if (name == null) return null;
        String n = name.toLowerCase().trim();
        return switch (n) {
            case "sin" -> "\\sin ";
            case "cos" -> "\\cos ";
            case "tan" -> "\\tan ";
            case "cot" -> "\\cot ";
            case "sec" -> "\\sec ";
            case "csc" -> "\\csc ";
            case "arcsin" -> "\\arcsin ";
            case "arccos" -> "\\arccos ";
            case "arctan" -> "\\arctan ";
            case "sinh" -> "\\sinh ";
            case "cosh" -> "\\cosh ";
            case "tanh" -> "\\tanh ";
            case "log" -> "\\log ";
            case "ln" -> "\\ln ";
            case "lg" -> "\\lg ";
            case "exp" -> "\\exp ";
            case "lim" -> "\\lim ";
            case "max" -> "\\max ";
            case "min" -> "\\min ";
            case "sup" -> "\\sup ";
            case "inf" -> "\\inf ";
            case "det" -> "\\det ";
            case "dim" -> "\\dim ";
            case "gcd" -> "\\gcd ";
            case "mod" -> "\\bmod ";
            default -> null;
        };
    }

    /**
     * 处理 m:acc (重音/上方符号)
     */
    private static void processAccent(Element elem, StringBuilder latex) {
        String chr = "^"; // 默认 hat
        Element accPr = getFirstChild(elem, "accPr");
        if (accPr != null) {
            Element chrElem = getFirstChild(accPr, "chr");
            if (chrElem != null) {
                String val = getAttrVal(chrElem);
                if (val != null) chr = val;
            }
        }

        String base = processChildToString(elem, "e");
        String latexAcc = mapAccent(chr);
        latex.append(latexAcc).append("{").append(base).append("}");
    }

    private static String mapAccent(String chr) {
        if (chr == null || chr.isEmpty()) return "\\hat";
        char c = chr.charAt(0);
        return switch (c) {
            case '̂', '^' -> "\\hat";
            case '̃', '~' -> "\\tilde";
            case '̇', '˙' -> "\\dot";
            case '̈', '¨' -> "\\ddot";
            case '̄', 'ˉ', '¯' -> "\\bar";
            case '⃗', '→' -> "\\vec";
            case '̆', '˘' -> "\\breve";
            case '̌', 'ˇ' -> "\\check";
            default -> "\\hat";
        };
    }

    /**
     * 处理 m:bar (上/下横线)
     */
    private static void processBar(Element elem, StringBuilder latex) {
        // 检查位置 (上方或下方)
        String pos = "top";
        Element barPr = getFirstChild(elem, "barPr");
        if (barPr != null) {
            Element posElem = getFirstChild(barPr, "pos");
            if (posElem != null) {
                String val = getAttrVal(posElem);
                if (val != null) pos = val;
            }
        }

        String base = processChildToString(elem, "e");
        if ("bot".equals(pos)) {
            latex.append("\\underline{").append(base).append("}");
        } else {
            latex.append("\\overline{").append(base).append("}");
        }
    }

    /**
     * 处理 m:m (矩阵)
     */
    private static void processMatrix(Element elem, StringBuilder latex) {
        latex.append("\\begin{matrix}");

        List<Element> rows = getChildren(elem, "mr");
        for (int r = 0; r < rows.size(); r++) {
            if (r > 0) latex.append(" \\\\ ");
            List<Element> cells = getChildren(rows.get(r), "e");
            for (int c = 0; c < cells.size(); c++) {
                if (c > 0) latex.append(" & ");
                StringBuilder cellLatex = new StringBuilder();
                processChildren(cells.get(c), cellLatex);
                latex.append(cellLatex);
            }
        }

        latex.append("\\end{matrix}");
    }

    /**
     * 处理 m:eqArr (方程组)
     */
    private static void processEquationArray(Element elem, StringBuilder latex) {
        latex.append("\\begin{aligned}");

        List<Element> eList = getChildren(elem, "e");
        for (int i = 0; i < eList.size(); i++) {
            if (i > 0) latex.append(" \\\\ ");
            StringBuilder lineLatex = new StringBuilder();
            processChildren(eList.get(i), lineLatex);
            latex.append(lineLatex);
        }

        latex.append("\\end{aligned}");
    }

    /**
     * 处理 m:limLow (下极限)
     */
    private static void processLimLow(Element elem, StringBuilder latex) {
        String base = processChildToString(elem, "e");
        String lim = processChildToString(elem, "lim");
        latex.append("{").append(base).append("}_{").append(lim).append("}");
    }

    /**
     * 处理 m:limUpp (上极限)
     */
    private static void processLimUpp(Element elem, StringBuilder latex) {
        String base = processChildToString(elem, "e");
        String lim = processChildToString(elem, "lim");
        latex.append("{").append(base).append("}^{").append(lim).append("}");
    }

    /**
     * 处理 m:groupChr (组字符)
     */
    private static void processGroupChar(Element elem, StringBuilder latex) {
        String chr = "⏟"; // 默认下花括号
        String pos = "bot";
        Element groupChrPr = getFirstChild(elem, "groupChrPr");
        if (groupChrPr != null) {
            Element chrElem = getFirstChild(groupChrPr, "chr");
            if (chrElem != null) {
                String val = getAttrVal(chrElem);
                if (val != null) chr = val;
            }
            Element posElem = getFirstChild(groupChrPr, "pos");
            if (posElem != null) {
                String val = getAttrVal(posElem);
                if (val != null) pos = val;
            }
        }

        String base = processChildToString(elem, "e");

        if ("⏟".equals(chr) || "bot".equals(pos)) {
            latex.append("\\underbrace{").append(base).append("}");
        } else if ("⏞".equals(chr) || "top".equals(pos)) {
            latex.append("\\overbrace{").append(base).append("}");
        } else {
            latex.append(base);
        }
    }

    /**
     * 处理 m:borderBox
     */
    private static void processBorderBox(Element elem, StringBuilder latex) {
        String base = processChildToString(elem, "e");
        latex.append("\\boxed{").append(base).append("}");
    }

    /**
     * 处理 m:box
     */
    private static void processBox(Element elem, StringBuilder latex) {
        processChildren(elem, latex);
    }

    // ==================== 辅助方法 ====================

    /**
     * 处理子元素并返回 LaTeX 字符串
     */
    private static String processChildToString(Element parent, String childLocalName) {
        Element child = getFirstChild(parent, childLocalName);
        if (child == null) return "";
        StringBuilder sb = new StringBuilder();
        processChildren(child, sb);
        return sb.toString().trim();
    }

    /**
     * 获取第一个匹配本地名称的子元素
     */
    private static Element getFirstChild(Element parent, String localName) {
        NodeList children = parent.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node child = children.item(i);
            if (child.getNodeType() == Node.ELEMENT_NODE) {
                String name = child.getLocalName();
                if (name == null) name = child.getNodeName();
                if (name.contains(":")) name = name.substring(name.indexOf(':') + 1);
                if (localName.equals(name)) {
                    return (Element) child;
                }
            }
        }
        return null;
    }

    /**
     * 获取所有匹配本地名称的子元素
     */
    private static List<Element> getChildren(Element parent, String localName) {
        List<Element> result = new ArrayList<>();
        NodeList children = parent.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node child = children.item(i);
            if (child.getNodeType() == Node.ELEMENT_NODE) {
                String name = child.getLocalName();
                if (name == null) name = child.getNodeName();
                if (name.contains(":")) name = name.substring(name.indexOf(':') + 1);
                if (localName.equals(name)) {
                    result.add((Element) child);
                }
            }
        }
        return result;
    }

    /**
     * 获取子元素中 m:t 的文本内容
     */
    private static String getChildText(Element parent, String childLocalName) {
        Element child = getFirstChild(parent, childLocalName);
        if (child == null) return "";
        return child.getTextContent();
    }

    /**
     * 获取元素的 m:val 属性
     */
    private static String getAttrVal(Element elem) {
        String val = elem.getAttributeNS(MATH_NS, "val");
        if (val != null && !val.isEmpty()) return val;
        val = elem.getAttribute("m:val");
        if (val != null && !val.isEmpty()) return val;
        val = elem.getAttribute("val");
        if (val != null && !val.isEmpty()) return val;
        return null;
    }

    /**
     * 从 XML 中提取纯文本 (回退方案)
     */
    private static String extractPlainText(String xml) {
        if (xml == null) return "";
        // 简单去除所有 XML 标签
        return xml.replaceAll("<[^>]+>", "").trim();
    }
}

```

Now let me rewrite the DocxMarkdownConverter with enhanced structure preservation, math formulas, and inline images:

```java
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

```

Now let me rewrite the PdfMarkdownConverter with enhanced structure detection:

```java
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

                    if (totalPages > 1) {
                        md.heading(2, "第 " + pageNumber + " 页");
                    }

                    // 结构化处理: 根据字体大小识别标题和列表
                    processStructuredText(extractedText, lineInfos, md);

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
     */
    private void processStructuredText(String text, List<LineInfo> lineInfos, MarkdownBuilder md) {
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

```

Now let me check for linter errors on the modified files:

Now update the WebConfig to serve images as static resources:

```java
package com.yys.file2markdown.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web 配置: CORS 跨域支持 + 静态资源映射
 */
@Configuration
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {

    private final AppConfig appConfig;

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOriginPatterns("*")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(true)
                .maxAge(3600);
    }

    /**
     * 映射图片输出目录为 /images/** 静态资源
     * 使转换过程中提取的图片可以通过 HTTP 访问
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String imageDir = appConfig.getImageOutputDir();
        // 确保路径以 / 结尾
        if (!imageDir.endsWith("/")) {
            imageDir += "/";
        }
        // 如果是相对路径, 转为 file: 协议
        if (!imageDir.startsWith("file:") && !imageDir.startsWith("/")) {
            imageDir = "file:./" + imageDir;
        } else if (imageDir.startsWith("/")) {
            imageDir = "file:" + imageDir;
        }

        registry.addResourceHandler("/images/**")
                .addResourceLocations(imageDir)
                .setCachePeriod(3600);
    }
}


```

Now let me update the frontend with Office preview support (mammoth.js for DOCX, SheetJS for XLSX) and KaTeX for math rendering:

```html
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>File2Markdown - 文件转 Markdown 服务</title>
    <link rel="icon" type="image/svg+xml" href="/favicon.svg">
    <!-- Marked.js: Markdown 渲染 -->
    <script src="https://cdn.jsdelivr.net/npm/marked/marked.min.js"></script>
    <!-- highlight.js: 代码高亮 -->
    <link rel="stylesheet" href="https://cdn.jsdelivr.net/gh/highlightjs/cdn-release@11.9.0/build/styles/github.min.css">
    <script src="https://cdn.jsdelivr.net/gh/highlightjs/cdn-release@11.9.0/build/highlight.min.js"></script>
    <!-- KaTeX: LaTeX 数学公式渲染 -->
    <link rel="stylesheet" href="https://cdn.jsdelivr.net/npm/katex@0.16.9/dist/katex.min.css">
    <script src="https://cdn.jsdelivr.net/npm/katex@0.16.9/dist/katex.min.js"></script>
    <script src="https://cdn.jsdelivr.net/npm/katex@0.16.9/dist/contrib/auto-render.min.js"></script>
    <!-- Mammoth.js: DOCX 预览 -->
    <script src="https://cdn.jsdelivr.net/npm/mammoth@1.6.0/mammoth.browser.min.js"></script>
    <!-- SheetJS: XLSX/XLS 预览 -->
    <script src="https://cdn.jsdelivr.net/npm/xlsx@0.18.5/dist/xlsx.full.min.js"></script>
    <style>
        /* ==================== 全局样式 ==================== */
        * { margin: 0; padding: 0; box-sizing: border-box; }
        body {
            font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, "Helvetica Neue", Arial, "Noto Sans SC", sans-serif;
            background: #f0f2f5;
            color: #333;
            min-height: 100vh;
        }
        .container {
            max-width: 1200px;
            margin: 0 auto;
            padding: 24px;
        }

        /* ==================== 顶部标题 ==================== */
        .header {
            text-align: center;
            padding: 32px 0 16px;
        }
        .header h1 {
            font-size: 28px;
            color: #1a1a2e;
            font-weight: 700;
        }
        .header p {
            color: #666;
            margin-top: 8px;
            font-size: 14px;
        }
        .supported-types {
            display: flex;
            flex-wrap: wrap;
            justify-content: center;
            gap: 6px;
            margin-top: 12px;
        }
        .type-tag {
            display: inline-block;
            padding: 2px 10px;
            background: #e8f4fd;
            color: #1890ff;
            border-radius: 12px;
            font-size: 12px;
            font-weight: 500;
        }

        /* ==================== 上传区域 ==================== */
        .upload-area {
            margin: 24px 0;
            border: 2px dashed #d0d5dd;
            border-radius: 12px;
            padding: 48px 24px;
            text-align: center;
            background: #fff;
            cursor: pointer;
            transition: all 0.3s;
            position: relative;
        }
        .upload-area:hover, .upload-area.dragover {
            border-color: #1890ff;
            background: #f0f7ff;
        }
        .upload-area.dragover {
            transform: scale(1.01);
        }
        .upload-icon {
            font-size: 48px;
            margin-bottom: 12px;
        }
        .upload-area h3 {
            font-size: 16px;
            color: #333;
            margin-bottom: 6px;
        }
        .upload-area p {
            color: #999;
            font-size: 13px;
        }
        .upload-area input[type="file"] {
            display: none;
        }
        .btn-upload {
            display: inline-block;
            margin-top: 16px;
            padding: 8px 24px;
            background: #1890ff;
            color: #fff;
            border: none;
            border-radius: 6px;
            font-size: 14px;
            cursor: pointer;
            transition: background 0.2s;
        }
        .btn-upload:hover { background: #096dd9; }

        /* ==================== 文件列表 ==================== */
        .file-list-section {
            background: #fff;
            border-radius: 12px;
            padding: 20px;
            margin-bottom: 24px;
            box-shadow: 0 1px 3px rgba(0,0,0,0.06);
        }
        .file-list-section h2 {
            font-size: 16px;
            margin-bottom: 16px;
            display: flex;
            align-items: center;
            gap: 8px;
        }
        .file-count {
            background: #1890ff;
            color: #fff;
            border-radius: 10px;
            padding: 1px 8px;
            font-size: 12px;
            font-weight: 500;
        }
        .file-table {
            width: 100%;
            border-collapse: collapse;
        }
        .file-table th {
            text-align: left;
            padding: 10px 12px;
            background: #fafafa;
            border-bottom: 1px solid #eee;
            font-weight: 600;
            font-size: 13px;
            color: #666;
        }
        .file-table td {
            padding: 12px;
            border-bottom: 1px solid #f0f0f0;
            font-size: 13px;
            vertical-align: middle;
        }
        .file-table tr:hover td { background: #fafbfc; }
        .file-name-cell {
            display: flex;
            align-items: center;
            gap: 8px;
        }
        .file-icon {
            width: 32px;
            height: 32px;
            border-radius: 6px;
            display: flex;
            align-items: center;
            justify-content: center;
            font-size: 12px;
            font-weight: 700;
            color: #fff;
            flex-shrink: 0;
        }
        .file-size { color: #999; }

        /* 状态标签 */
        .status-tag {
            display: inline-flex;
            align-items: center;
            gap: 4px;
            padding: 3px 10px;
            border-radius: 12px;
            font-size: 12px;
            font-weight: 500;
        }
        .status-waiting { background: #f0f0f0; color: #999; }
        .status-converting { background: #fff7e6; color: #fa8c16; }
        .status-success { background: #f6ffed; color: #52c41a; }
        .status-error { background: #fff1f0; color: #ff4d4f; }

        .error-msg {
            font-size: 12px;
            color: #ff4d4f;
            margin-top: 4px;
            max-width: 260px;
            word-break: break-all;
        }

        /* 按钮 */
        .btn-preview {
            padding: 4px 12px;
            background: #1890ff;
            color: #fff;
            border: none;
            border-radius: 4px;
            cursor: pointer;
            font-size: 12px;
            transition: background 0.2s;
        }
        .btn-preview:hover { background: #096dd9; }
        .btn-preview:disabled {
            background: #d9d9d9;
            cursor: not-allowed;
        }
        .btn-download {
            padding: 4px 12px;
            background: #52c41a;
            color: #fff;
            border: none;
            border-radius: 4px;
            cursor: pointer;
            font-size: 12px;
            margin-left: 6px;
            transition: background 0.2s;
        }
        .btn-download:hover { background: #389e0d; }

        /* 转换全部按钮 */
        .actions-bar {
            display: flex;
            justify-content: space-between;
            align-items: center;
            margin-bottom: 16px;
        }
        .btn-convert-all {
            padding: 8px 20px;
            background: #722ed1;
            color: #fff;
            border: none;
            border-radius: 6px;
            cursor: pointer;
            font-size: 14px;
            font-weight: 500;
            transition: background 0.2s;
        }
        .btn-convert-all:hover { background: #531dab; }
        .btn-convert-all:disabled { background: #d9d9d9; cursor: not-allowed; }
        .btn-clear {
            padding: 8px 16px;
            background: #fff;
            color: #666;
            border: 1px solid #d9d9d9;
            border-radius: 6px;
            cursor: pointer;
            font-size: 13px;
            transition: all 0.2s;
        }
        .btn-clear:hover { border-color: #ff4d4f; color: #ff4d4f; }

        /* 进度条 */
        .progress-bar-container {
            width: 100%;
            height: 4px;
            background: #f0f0f0;
            border-radius: 2px;
            margin-top: 8px;
            overflow: hidden;
            display: none;
        }
        .progress-bar {
            height: 100%;
            background: linear-gradient(90deg, #1890ff, #722ed1);
            border-radius: 2px;
            transition: width 0.3s;
            width: 0%;
        }

        /* ==================== 预览弹窗 ==================== */
        .modal-overlay {
            display: none;
            position: fixed;
            top: 0; left: 0;
            width: 100%; height: 100%;
            background: rgba(0,0,0,0.5);
            z-index: 1000;
            justify-content: center;
            align-items: center;
        }
        .modal-overlay.active { display: flex; }
        .modal {
            width: 95vw;
            height: 90vh;
            background: #fff;
            border-radius: 12px;
            display: flex;
            flex-direction: column;
            overflow: hidden;
            box-shadow: 0 8px 40px rgba(0,0,0,0.2);
        }
        .modal-header {
            padding: 16px 24px;
            border-bottom: 1px solid #eee;
            display: flex;
            justify-content: space-between;
            align-items: center;
            flex-shrink: 0;
        }
        .modal-header h3 {
            font-size: 16px;
            font-weight: 600;
        }
        .modal-close {
            width: 32px; height: 32px;
            border: none;
            background: #f5f5f5;
            border-radius: 50%;
            font-size: 18px;
            cursor: pointer;
            display: flex;
            align-items: center;
            justify-content: center;
            transition: background 0.2s;
        }
        .modal-close:hover { background: #ff4d4f; color: #fff; }

        .modal-body {
            flex: 1;
            display: flex;
            overflow: hidden;
        }
        .preview-pane {
            flex: 1;
            display: flex;
            flex-direction: column;
            overflow: hidden;
        }
        .preview-pane:first-child {
            border-right: 1px solid #eee;
        }
        .pane-header {
            padding: 10px 16px;
            background: #fafafa;
            border-bottom: 1px solid #eee;
            font-size: 13px;
            font-weight: 600;
            color: #666;
            flex-shrink: 0;
            display: flex;
            align-items: center;
            gap: 8px;
        }
        .pane-header .label {
            padding: 2px 8px;
            border-radius: 4px;
            font-size: 11px;
            font-weight: 600;
        }
        .label-original { background: #e6f7ff; color: #1890ff; }
        .label-markdown { background: #f6ffed; color: #52c41a; }
        .pane-content {
            flex: 1;
            overflow: auto;
            padding: 16px;
        }

        /* 原文件预览 */
        .original-preview {
            width: 100%;
            height: 100%;
        }
        .original-preview iframe {
            width: 100%;
            height: 100%;
            border: none;
        }
        .original-preview img {
            max-width: 100%;
            max-height: 100%;
            object-fit: contain;
        }
        .no-preview {
            display: flex;
            flex-direction: column;
            align-items: center;
            justify-content: center;
            height: 100%;
            color: #999;
        }
        .no-preview .icon { font-size: 48px; margin-bottom: 12px; }
        .no-preview p { font-size: 14px; }

        /* Office 预览容器 */
        .office-preview-container {
            width: 100%;
            height: 100%;
            overflow: auto;
            padding: 20px;
            background: #fff;
        }
        .office-preview-container table {
            border-collapse: collapse;
            width: 100%;
            font-size: 13px;
        }
        .office-preview-container th,
        .office-preview-container td {
            border: 1px solid #ddd;
            padding: 8px 12px;
            text-align: left;
        }
        .office-preview-container th {
            background: #f5f5f5;
            font-weight: 600;
        }
        .office-preview-container tr:nth-child(even) {
            background: #fafafa;
        }
        .office-preview-loading {
            display: flex;
            align-items: center;
            justify-content: center;
            height: 100%;
            color: #999;
            font-size: 14px;
        }
        .office-preview-loading .spinner-lg {
            display: inline-block;
            width: 24px;
            height: 24px;
            border: 3px solid #1890ff;
            border-top-color: transparent;
            border-radius: 50%;
            animation: spin 0.8s linear infinite;
            margin-right: 8px;
        }
        .sheet-tabs {
            display: flex;
            gap: 0;
            border-bottom: 2px solid #eee;
            margin-bottom: 12px;
            flex-wrap: wrap;
        }
        .sheet-tab {
            padding: 6px 16px;
            cursor: pointer;
            font-size: 12px;
            color: #666;
            border-bottom: 2px solid transparent;
            margin-bottom: -2px;
            transition: all 0.2s;
        }
        .sheet-tab:hover { color: #1890ff; }
        .sheet-tab.active {
            color: #1890ff;
            border-bottom-color: #1890ff;
            font-weight: 600;
        }

        /* Markdown 预览 */
        .markdown-body {
            line-height: 1.7;
            font-size: 14px;
        }
        .markdown-body h1 { font-size: 24px; margin: 16px 0 8px; padding-bottom: 8px; border-bottom: 1px solid #eee; }
        .markdown-body h2 { font-size: 20px; margin: 14px 0 6px; padding-bottom: 6px; border-bottom: 1px solid #f0f0f0; }
        .markdown-body h3 { font-size: 16px; margin: 12px 0 4px; }
        .markdown-body p { margin: 8px 0; }
        .markdown-body ul, .markdown-body ol { padding-left: 24px; margin: 8px 0; }
        .markdown-body li { margin: 4px 0; }
        .markdown-body table { border-collapse: collapse; margin: 12px 0; width: 100%; }
        .markdown-body th, .markdown-body td {
            border: 1px solid #ddd;
            padding: 8px 12px;
            text-align: left;
            font-size: 13px;
        }
        .markdown-body th { background: #fafafa; font-weight: 600; }
        .markdown-body tr:nth-child(even) { background: #fafafa; }
        .markdown-body code {
            background: #f5f5f5;
            padding: 2px 6px;
            border-radius: 3px;
            font-size: 13px;
            font-family: "SFMono-Regular", Consolas, "Liberation Mono", Menlo, monospace;
        }
        .markdown-body pre {
            background: #f6f8fa;
            padding: 12px 16px;
            border-radius: 6px;
            overflow-x: auto;
            margin: 12px 0;
        }
        .markdown-body pre code { background: none; padding: 0; }
        .markdown-body blockquote {
            border-left: 4px solid #ddd;
            padding-left: 16px;
            color: #666;
            margin: 8px 0;
        }
        .markdown-body hr { border: none; border-top: 1px solid #eee; margin: 16px 0; }
        .markdown-body img { max-width: 100%; }

        /* Markdown 源码 Tab */
        .pane-tabs {
            display: flex;
            gap: 0;
            flex-shrink: 0;
            background: #fafafa;
            border-bottom: 1px solid #eee;
        }
        .pane-tab {
            padding: 8px 20px;
            font-size: 13px;
            cursor: pointer;
            border-bottom: 2px solid transparent;
            color: #666;
            transition: all 0.2s;
        }
        .pane-tab:hover { color: #1890ff; }
        .pane-tab.active {
            color: #1890ff;
            border-bottom-color: #1890ff;
            font-weight: 600;
        }
        .md-source {
            font-family: "SFMono-Regular", Consolas, monospace;
            font-size: 13px;
            line-height: 1.6;
            white-space: pre-wrap;
            word-break: break-all;
            color: #333;
        }

        /* ==================== 空状态 ==================== */
        .empty-state {
            text-align: center;
            padding: 40px;
            color: #999;
        }
        .empty-state .icon { font-size: 40px; margin-bottom: 8px; }

        /* ==================== 加载动画 ==================== */
        .spinner {
            display: inline-block;
            width: 14px; height: 14px;
            border: 2px solid #fa8c16;
            border-top-color: transparent;
            border-radius: 50%;
            animation: spin 0.8s linear infinite;
        }
        @keyframes spin { to { transform: rotate(360deg); } }

        /* ==================== 响应式 ==================== */
        @media (max-width: 768px) {
            .modal { width: 100vw; height: 100vh; border-radius: 0; }
            .modal-body { flex-direction: column; }
            .preview-pane:first-child { border-right: none; border-bottom: 1px solid #eee; }
        }
    </style>
</head>
<body>

<div class="container">
    <!-- 标题 -->
    <div class="header">
        <h1>File2Markdown</h1>
        <p>上传文件，一键转换为 Markdown 格式 —— 适用于 RAG 知识库构建</p>
        <div class="supported-types" id="supportedTypes"></div>
    </div>

    <!-- 上传区域 -->
    <div class="upload-area" id="uploadArea">
        <div class="upload-icon">📁</div>
        <h3>拖拽文件到此处，或点击选择文件</h3>
        <p>支持同时上传多个文件，单个文件最大 100MB</p>
        <button class="btn-upload" onclick="document.getElementById('fileInput').click()">选择文件</button>
        <input type="file" id="fileInput" multiple>
    </div>

    <!-- 文件列表 -->
    <div class="file-list-section" id="fileListSection" style="display:none;">
        <div class="actions-bar">
            <h2>文件列表 <span class="file-count" id="fileCount">0</span></h2>
            <div>
                <button class="btn-clear" onclick="clearAll()">清空列表</button>
                <button class="btn-convert-all" id="btnConvertAll" onclick="convertAll()">开始转换</button>
            </div>
        </div>
        <div class="progress-bar-container" id="progressContainer">
            <div class="progress-bar" id="progressBar"></div>
        </div>
        <table class="file-table">
            <thead>
                <tr>
                    <th style="width:5%">#</th>
                    <th style="width:30%">文件名</th>
                    <th style="width:10%">大小</th>
                    <th style="width:10%">类型</th>
                    <th style="width:15%">状态</th>
                    <th style="width:10%">耗时</th>
                    <th style="width:20%">操作</th>
                </tr>
            </thead>
            <tbody id="fileTableBody"></tbody>
        </table>
    </div>
</div>

<!-- 预览弹窗 -->
<div class="modal-overlay" id="previewModal">
    <div class="modal">
        <div class="modal-header">
            <h3 id="previewTitle">文件预览</h3>
            <button class="modal-close" onclick="closePreview()">✕</button>
        </div>
        <div class="modal-body">
            <!-- 左侧: 原文件预览 -->
            <div class="preview-pane">
                <div class="pane-header">
                    <span class="label label-original">原始文件</span>
                    <span id="previewOriginalName"></span>
                </div>
                <div class="pane-content" id="originalPreviewContent"></div>
            </div>
            <!-- 右侧: Markdown 预览 -->
            <div class="preview-pane">
                <div class="pane-header">
                    <span class="label label-markdown">Markdown</span>
                    <span id="previewMdInfo"></span>
                </div>
                <div class="pane-tabs">
                    <div class="pane-tab active" onclick="switchMdTab('rendered', this)">渲染预览</div>
                    <div class="pane-tab" onclick="switchMdTab('source', this)">Markdown 源码</div>
                </div>
                <div class="pane-content" id="mdPreviewContent"></div>
            </div>
        </div>
    </div>
</div>

<script>
    // ==================== 全局状态 ====================
    const fileList = []; // { id, file, status, result, error }
    let convertedCount = 0;

    // 文件类型颜色映射
    const typeColors = {
        doc: '#2b579a', docx: '#2b579a',
        xls: '#217346', xlsx: '#217346',
        ppt: '#d24726', pptx: '#d24726',
        pdf: '#e44d26', csv: '#217346',
        txt: '#666', json: '#f7df1e',
        jpg: '#ff6b6b', jpeg: '#ff6b6b', png: '#4ecdc4',
        eml: '#9b59b6', html: '#e44d26', htm: '#e44d26',
    };

    // ==================== 初始化 ====================
    document.addEventListener('DOMContentLoaded', () => {
        loadSupportedTypes();
        setupUploadArea();
        setupMarked();
    });

    function setupMarked() {
        marked.setOptions({
            highlight: function(code, lang) {
                if (lang && hljs.getLanguage(lang)) {
                    return hljs.highlight(code, { language: lang }).value;
                }
                return hljs.highlightAuto(code).value;
            },
            breaks: true,
            gfm: true
        });
    }

    async function loadSupportedTypes() {
        try {
            const resp = await fetch('/api/v1/convert/supported-types');
            const data = await resp.json();
            const container = document.getElementById('supportedTypes');
            if (data.types) {
                container.innerHTML = data.types.map(t => `<span class="type-tag">.${t}</span>`).join('');
            }
        } catch (e) {
            console.warn('加载支持类型失败', e);
        }
    }

    // ==================== 上传区域 ====================
    function setupUploadArea() {
        const area = document.getElementById('uploadArea');
        const input = document.getElementById('fileInput');

        // 拖拽
        area.addEventListener('dragover', (e) => {
            e.preventDefault();
            area.classList.add('dragover');
        });
        area.addEventListener('dragleave', () => {
            area.classList.remove('dragover');
        });
        area.addEventListener('drop', (e) => {
            e.preventDefault();
            area.classList.remove('dragover');
            handleFiles(e.dataTransfer.files);
        });

        // 点击
        area.addEventListener('click', (e) => {
            if (e.target.tagName !== 'BUTTON') {
                input.click();
            }
        });
        input.addEventListener('change', () => {
            handleFiles(input.files);
            input.value = '';
        });
    }

    function handleFiles(files) {
        if (!files || files.length === 0) return;
        for (const file of files) {
            const id = Date.now() + '_' + Math.random().toString(36).substr(2, 6);
            fileList.push({ id, file, status: 'waiting', result: null, error: null });
        }
        renderFileList();
    }

    // ==================== 文件列表渲染 ====================
    function renderFileList() {
        const section = document.getElementById('fileListSection');
        const tbody = document.getElementById('fileTableBody');
        const countEl = document.getElementById('fileCount');

        if (fileList.length === 0) {
            section.style.display = 'none';
            return;
        }
        section.style.display = 'block';
        countEl.textContent = fileList.length;

        tbody.innerHTML = fileList.map((item, idx) => {
            const ext = getExtension(item.file.name);
            const color = typeColors[ext] || '#999';
            const size = formatSize(item.file.size);

            let statusHtml = '';
            let actionsHtml = '';
            let timeHtml = '-';

            switch (item.status) {
                case 'waiting':
                    statusHtml = '<span class="status-tag status-waiting">⏳ 等待转换</span>';
                    break;
                case 'converting':
                    statusHtml = '<span class="status-tag status-converting"><span class="spinner"></span> 转换中</span>';
                    break;
                case 'success':
                    statusHtml = '<span class="status-tag status-success">✅ 转换成功</span>';
                    timeHtml = item.result?.convertTimeMs ? `${item.result.convertTimeMs}ms` : '-';
                    actionsHtml = `
                        <button class="btn-preview" onclick="openPreview('${item.id}')">预览</button>
                        <button class="btn-download" onclick="downloadMd('${item.id}')">下载 .md</button>
                    `;
                    break;
                case 'error':
                    statusHtml = `
                        <span class="status-tag status-error">❌ 转换失败</span>
                        <div class="error-msg">${item.error || '未知错误'}</div>
                    `;
                    break;
            }

            return `
                <tr>
                    <td>${idx + 1}</td>
                    <td>
                        <div class="file-name-cell">
                            <div class="file-icon" style="background:${color}">${ext.toUpperCase().substring(0, 4)}</div>
                            <span title="${item.file.name}">${truncate(item.file.name, 40)}</span>
                        </div>
                    </td>
                    <td class="file-size">${size}</td>
                    <td><span class="type-tag">.${ext}</span></td>
                    <td>${statusHtml}</td>
                    <td class="file-size">${timeHtml}</td>
                    <td>${actionsHtml}</td>
                </tr>
            `;
        }).join('');
    }

    // ==================== 转换逻辑 ====================
    async function convertAll() {
        const btn = document.getElementById('btnConvertAll');
        const progressContainer = document.getElementById('progressContainer');
        const progressBar = document.getElementById('progressBar');

        const pendingItems = fileList.filter(f => f.status === 'waiting' || f.status === 'error');
        if (pendingItems.length === 0) return;

        btn.disabled = true;
        btn.textContent = '转换中...';
        progressContainer.style.display = 'block';
        convertedCount = 0;

        const total = pendingItems.length;

        for (const item of pendingItems) {
            item.status = 'converting';
            item.error = null;
            renderFileList();

            try {
                const formData = new FormData();
                formData.append('file', item.file);

                const resp = await fetch('/api/v1/convert', {
                    method: 'POST',
                    body: formData
                });

                const data = await resp.json();

                if (resp.ok && data.success) {
                    item.status = 'success';
                    item.result = data;
                } else {
                    item.status = 'error';
                    item.error = data.message || `HTTP ${resp.status}`;
                }
            } catch (e) {
                item.status = 'error';
                item.error = e.message || '网络错误';
            }

            convertedCount++;
            progressBar.style.width = Math.round((convertedCount / total) * 100) + '%';
            renderFileList();
        }

        btn.disabled = false;
        btn.textContent = '开始转换';
        setTimeout(() => {
            progressContainer.style.display = 'none';
            progressBar.style.width = '0%';
        }, 1500);
    }

    // ==================== 预览 ====================
    function openPreview(id) {
        const item = fileList.find(f => f.id === id);
        if (!item || !item.result) return;

        const modal = document.getElementById('previewModal');
        document.getElementById('previewTitle').textContent = `预览: ${item.file.name}`;
        document.getElementById('previewOriginalName').textContent = item.file.name;
        document.getElementById('previewMdInfo').textContent =
            `${(item.result.markdown || '').length} 字符 | 转换耗时 ${item.result.convertTimeMs || 0}ms`;

        // 左侧: 原文件预览
        renderOriginalPreview(item);

        // 右侧: Markdown 预览 (默认渲染视图)
        renderMdPreview(item.result.markdown, 'rendered');

        // 重置 tab 状态
        document.querySelectorAll('.pane-tab').forEach((tab, i) => {
            tab.classList.toggle('active', i === 0);
        });

        // 保存当前预览的 markdown 到全局供 tab 切换使用
        window._currentPreviewMd = item.result.markdown;

        modal.classList.add('active');
        document.body.style.overflow = 'hidden';
    }

    function closePreview() {
        document.getElementById('previewModal').classList.remove('active');
        document.body.style.overflow = '';
        // 清理 blob URL
        const originalContent = document.getElementById('originalPreviewContent');
        const iframe = originalContent.querySelector('iframe');
        if (iframe && iframe.src.startsWith('blob:')) {
            URL.revokeObjectURL(iframe.src);
        }
        const img = originalContent.querySelector('img');
        if (img && img.src.startsWith('blob:')) {
            URL.revokeObjectURL(img.src);
        }
    }

    function renderOriginalPreview(item) {
        const container = document.getElementById('originalPreviewContent');
        const ext = getExtension(item.file.name);
        const fileUrl = URL.createObjectURL(item.file);

        if (ext === 'pdf') {
            container.innerHTML = `<div class="original-preview"><iframe src="${fileUrl}"></iframe></div>`;
        } else if (['jpg', 'jpeg', 'png', 'gif', 'bmp', 'webp'].includes(ext)) {
            container.innerHTML = `<div class="original-preview" style="display:flex;align-items:center;justify-content:center;height:100%;">
                <img src="${fileUrl}" alt="${item.file.name}">
            </div>`;
        } else if (['html', 'htm'].includes(ext)) {
            container.innerHTML = `<div class="original-preview"><iframe src="${fileUrl}" sandbox="allow-same-origin"></iframe></div>`;
        } else if (['txt', 'csv', 'json', 'md'].includes(ext)) {
            // 纯文本类可以读取内容展示
            const reader = new FileReader();
            reader.onload = (e) => {
                const text = e.target.result;
                container.innerHTML = `<pre style="white-space:pre-wrap;word-break:break-all;font-size:13px;line-height:1.6;font-family:Consolas,monospace;">${escapeHtml(text)}</pre>`;
            };
            reader.readAsText(item.file);
        } else if (ext === 'docx') {
            // ===== DOCX 预览: 使用 mammoth.js =====
            renderDocxPreview(item.file, container);
        } else if (['xlsx', 'xls'].includes(ext)) {
            // ===== Excel 预览: 使用 SheetJS =====
            renderExcelPreview(item.file, container);
        } else if (['pptx', 'ppt'].includes(ext)) {
            // ===== PPT 预览: 显示提取的文本内容 =====
            renderPptPreview(item, container, ext);
        } else if (ext === 'doc') {
            // ===== DOC 预览: 显示转换后的文本摘要 =====
            renderDocPreview(item, container);
        } else {
            // 其他未知类型
            const color = typeColors[ext] || '#999';
            container.innerHTML = `
                <div class="no-preview">
                    <div class="file-icon" style="background:${color};width:64px;height:64px;font-size:20px;border-radius:12px;">${ext.toUpperCase()}</div>
                    <p style="margin-top:16px;font-size:15px;font-weight:600;">${item.file.name}</p>
                    <p style="margin-top:8px;">此文件类型不支持浏览器内直接预览</p>
                    <p style="margin-top:4px;font-size:12px;color:#bbb;">文件大小: ${formatSize(item.file.size)}</p>
                </div>
            `;
        }
    }

    // ===== DOCX 预览 (mammoth.js) =====
    async function renderDocxPreview(file, container) {
        container.innerHTML = `<div class="office-preview-loading"><span class="spinner-lg"></span> 正在解析 DOCX 文件...</div>`;

        try {
            const arrayBuffer = await file.arrayBuffer();
            const result = await mammoth.convertToHtml({ arrayBuffer: arrayBuffer }, {
                styleMap: [
                    "p[style-name='Heading 1'] => h1:fresh",
                    "p[style-name='Heading 2'] => h2:fresh",
                    "p[style-name='Heading 3'] => h3:fresh",
                    "p[style-name='Heading 4'] => h4:fresh",
                ]
            });
            container.innerHTML = `<div class="office-preview-container">${result.value}</div>`;

            // 如果有警告信息
            if (result.messages && result.messages.length > 0) {
                console.log('Mammoth warnings:', result.messages);
            }
        } catch (e) {
            console.error('DOCX preview failed:', e);
            container.innerHTML = `
                <div class="no-preview">
                    <div class="icon">📄</div>
                    <p style="margin-top:8px;font-weight:600;">DOCX 预览加载失败</p>
                    <p style="margin-top:4px;font-size:12px;color:#bbb;">${e.message || '未知错误'}</p>
                    <p style="margin-top:8px;font-size:13px;">请查看右侧的 Markdown 转换结果</p>
                </div>
            `;
        }
    }

    // ===== Excel 预览 (SheetJS) =====
    async function renderExcelPreview(file, container) {
        container.innerHTML = `<div class="office-preview-loading"><span class="spinner-lg"></span> 正在解析 Excel 文件...</div>`;

        try {
            const arrayBuffer = await file.arrayBuffer();
            const workbook = XLSX.read(arrayBuffer, { type: 'array' });
            const sheetNames = workbook.SheetNames;

            if (sheetNames.length === 0) {
                container.innerHTML = `<div class="no-preview"><p>Excel 文件为空</p></div>`;
                return;
            }

            // 构建 Sheet 标签页 + 表格内容
            let html = '<div class="office-preview-container">';

            // Sheet 标签
            if (sheetNames.length > 1) {
                html += '<div class="sheet-tabs">';
                sheetNames.forEach((name, idx) => {
                    html += `<div class="sheet-tab ${idx === 0 ? 'active' : ''}" 
                                 onclick="switchSheetTab(${idx}, this)">${escapeHtml(name)}</div>`;
                });
                html += '</div>';
            }

            // 每个 Sheet 的表格
            sheetNames.forEach((name, idx) => {
                const sheet = workbook.Sheets[name];
                const tableHtml = XLSX.utils.sheet_to_html(sheet, { id: `sheet-table-${idx}` });
                html += `<div class="sheet-content" id="sheet-content-${idx}" style="${idx > 0 ? 'display:none;' : ''}">`;
                html += tableHtml;
                html += '</div>';
            });

            html += '</div>';
            container.innerHTML = html;

        } catch (e) {
            console.error('Excel preview failed:', e);
            container.innerHTML = `
                <div class="no-preview">
                    <div class="icon">📊</div>
                    <p style="margin-top:8px;font-weight:600;">Excel 预览加载失败</p>
                    <p style="margin-top:4px;font-size:12px;color:#bbb;">${e.message || '未知错误'}</p>
                    <p style="margin-top:8px;font-size:13px;">请查看右侧的 Markdown 转换结果</p>
                </div>
            `;
        }
    }

    // Sheet 标签切换
    function switchSheetTab(idx, tabEl) {
        // 切换标签样式
        document.querySelectorAll('.sheet-tab').forEach(t => t.classList.remove('active'));
        tabEl.classList.add('active');
        // 切换内容
        document.querySelectorAll('.sheet-content').forEach((el, i) => {
            el.style.display = i === idx ? '' : 'none';
        });
    }

    // ===== PPT 预览 =====
    function renderPptPreview(item, container, ext) {
        // PPT/PPTX 无法在浏览器中直接渲染, 但我们可以展示文本摘要
        const markdown = item.result ? item.result.markdown : '';
        if (markdown) {
            container.innerHTML = `
                <div class="office-preview-container">
                    <div style="text-align:center;padding:12px;background:#fff7e6;border-radius:8px;margin-bottom:16px;">
                        <span style="color:#fa8c16;font-weight:600;">📊 PPT 内容预览</span>
                        <span style="color:#999;font-size:12px;margin-left:8px;">基于转换结果渲染</span>
                    </div>
                    <div class="markdown-body">${marked.parse(markdown)}</div>
                </div>
            `;
            // 高亮代码
            container.querySelectorAll('pre code').forEach(block => hljs.highlightElement(block));
        } else {
            const color = typeColors[ext] || '#d24726';
            container.innerHTML = `
                <div class="no-preview">
                    <div class="file-icon" style="background:${color};width:64px;height:64px;font-size:20px;border-radius:12px;">${ext.toUpperCase()}</div>
                    <p style="margin-top:16px;font-size:15px;font-weight:600;">${item.file.name}</p>
                    <p style="margin-top:8px;">PPT 文件暂不支持实时预览</p>
                    <p style="margin-top:4px;font-size:12px;color:#bbb;">请查看右侧的 Markdown 转换结果</p>
                </div>
            `;
        }
    }

    // ===== DOC 预览 =====
    function renderDocPreview(item, container) {
        const markdown = item.result ? item.result.markdown : '';
        if (markdown) {
            container.innerHTML = `
                <div class="office-preview-container">
                    <div style="text-align:center;padding:12px;background:#e6f7ff;border-radius:8px;margin-bottom:16px;">
                        <span style="color:#1890ff;font-weight:600;">📝 DOC 内容预览</span>
                        <span style="color:#999;font-size:12px;margin-left:8px;">基于转换结果渲染</span>
                    </div>
                    <div class="markdown-body">${marked.parse(markdown)}</div>
                </div>
            `;
            container.querySelectorAll('pre code').forEach(block => hljs.highlightElement(block));
            // 渲染数学公式
            renderMathInElement(container);
        } else {
            container.innerHTML = `
                <div class="no-preview">
                    <div class="file-icon" style="background:#2b579a;width:64px;height:64px;font-size:20px;border-radius:12px;">DOC</div>
                    <p style="margin-top:16px;font-size:15px;font-weight:600;">${item.file.name}</p>
                    <p style="margin-top:8px;">DOC 格式暂不支持浏览器实时预览</p>
                    <p style="margin-top:4px;font-size:12px;color:#bbb;">请查看右侧的 Markdown 转换结果</p>
                </div>
            `;
        }
    }

    function renderMdPreview(markdown, mode) {
        const container = document.getElementById('mdPreviewContent');
        if (mode === 'rendered') {
            container.innerHTML = `<div class="markdown-body">${marked.parse(markdown || '')}</div>`;
            // 高亮代码块
            container.querySelectorAll('pre code').forEach(block => hljs.highlightElement(block));
            // 渲染 LaTeX 数学公式
            renderMathInElement(container);
        } else {
            container.innerHTML = `<div class="md-source">${escapeHtml(markdown || '')}</div>`;
        }
    }

    /**
     * 使用 KaTeX 渲染元素内的数学公式
     */
    function renderMathInElement(element) {
        if (typeof renderMathInElement === 'function' && typeof katex !== 'undefined') {
            try {
                // 使用 KaTeX auto-render
                window.renderMathInElementFn(element, {
                    delimiters: [
                        {left: '$$', right: '$$', display: true},
                        {left: '$', right: '$', display: false},
                        {left: '\\(', right: '\\)', display: false},
                        {left: '\\[', right: '\\]', display: true}
                    ],
                    throwOnError: false,
                    errorColor: '#cc0000'
                });
            } catch (e) {
                console.warn('KaTeX 渲染失败:', e);
            }
        }
    }

    // 保存 KaTeX auto-render 函数引用 (避免与本地函数名冲突)
    document.addEventListener('DOMContentLoaded', () => {
        if (typeof window.renderMathInElement === 'function') {
            window.renderMathInElementFn = window.renderMathInElement;
        }
    });

    function switchMdTab(mode, tabEl) {
        document.querySelectorAll('.pane-tab').forEach(t => t.classList.remove('active'));
        tabEl.classList.add('active');
        renderMdPreview(window._currentPreviewMd, mode);
    }

    // ==================== 下载 Markdown ====================
    function downloadMd(id) {
        const item = fileList.find(f => f.id === id);
        if (!item || !item.result) return;

        const mdContent = item.result.markdown || '';
        const blob = new Blob([mdContent], { type: 'text/markdown;charset=utf-8' });
        const url = URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = item.file.name.replace(/\.[^.]+$/, '') + '.md';
        document.body.appendChild(a);
        a.click();
        document.body.removeChild(a);
        URL.revokeObjectURL(url);
    }

    // ==================== 工具函数 ====================
    function clearAll() {
        fileList.length = 0;
        renderFileList();
    }

    function getExtension(name) {
        return (name || '').split('.').pop().toLowerCase();
    }

    function formatSize(bytes) {
        if (bytes < 1024) return bytes + ' B';
        if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB';
        return (bytes / (1024 * 1024)).toFixed(1) + ' MB';
    }

    function truncate(str, len) {
        return str.length > len ? str.substring(0, len - 3) + '...' : str;
    }

    function escapeHtml(str) {
        const div = document.createElement('div');
        div.textContent = str;
        return div.innerHTML;
    }

    // ESC 关闭弹窗
    document.addEventListener('keydown', (e) => {
        if (e.key === 'Escape') closePreview();
    });
    // 点击遮罩关闭
    document.getElementById('previewModal').addEventListener('click', (e) => {
        if (e.target === e.currentTarget) closePreview();
    });
</script>

</body>
</html>

```

I notice a naming conflict in the JavaScript - the local function `renderMathInElement` shadows the KaTeX global function. Let me fix this:

```html
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>File2Markdown - 文件转 Markdown 服务</title>
    <link rel="icon" type="image/svg+xml" href="/favicon.svg">
    <!-- Marked.js: Markdown 渲染 -->
    <script src="https://cdn.jsdelivr.net/npm/marked/marked.min.js"></script>
    <!-- highlight.js: 代码高亮 -->
    <link rel="stylesheet" href="https://cdn.jsdelivr.net/gh/highlightjs/cdn-release@11.9.0/build/styles/github.min.css">
    <script src="https://cdn.jsdelivr.net/gh/highlightjs/cdn-release@11.9.0/build/highlight.min.js"></script>
    <!-- KaTeX: LaTeX 数学公式渲染 -->
    <link rel="stylesheet" href="https://cdn.jsdelivr.net/npm/katex@0.16.9/dist/katex.min.css">
    <script src="https://cdn.jsdelivr.net/npm/katex@0.16.9/dist/katex.min.js"></script>
    <script src="https://cdn.jsdelivr.net/npm/katex@0.16.9/dist/contrib/auto-render.min.js"></script>
    <!-- Mammoth.js: DOCX 预览 -->
    <script src="https://cdn.jsdelivr.net/npm/mammoth@1.6.0/mammoth.browser.min.js"></script>
    <!-- SheetJS: XLSX/XLS 预览 -->
    <script src="https://cdn.jsdelivr.net/npm/xlsx@0.18.5/dist/xlsx.full.min.js"></script>
    <style>
        /* ==================== 全局样式 ==================== */
        * { margin: 0; padding: 0; box-sizing: border-box; }
        body {
            font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, "Helvetica Neue", Arial, "Noto Sans SC", sans-serif;
            background: #f0f2f5;
            color: #333;
            min-height: 100vh;
        }
        .container {
            max-width: 1200px;
            margin: 0 auto;
            padding: 24px;
        }

        /* ==================== 顶部标题 ==================== */
        .header {
            text-align: center;
            padding: 32px 0 16px;
        }
        .header h1 {
            font-size: 28px;
            color: #1a1a2e;
            font-weight: 700;
        }
        .header p {
            color: #666;
            margin-top: 8px;
            font-size: 14px;
        }
        .supported-types {
            display: flex;
            flex-wrap: wrap;
            justify-content: center;
            gap: 6px;
            margin-top: 12px;
        }
        .type-tag {
            display: inline-block;
            padding: 2px 10px;
            background: #e8f4fd;
            color: #1890ff;
            border-radius: 12px;
            font-size: 12px;
            font-weight: 500;
        }

        /* ==================== 上传区域 ==================== */
        .upload-area {
            margin: 24px 0;
            border: 2px dashed #d0d5dd;
            border-radius: 12px;
            padding: 48px 24px;
            text-align: center;
            background: #fff;
            cursor: pointer;
            transition: all 0.3s;
            position: relative;
        }
        .upload-area:hover, .upload-area.dragover {
            border-color: #1890ff;
            background: #f0f7ff;
        }
        .upload-area.dragover {
            transform: scale(1.01);
        }
        .upload-icon {
            font-size: 48px;
            margin-bottom: 12px;
        }
        .upload-area h3 {
            font-size: 16px;
            color: #333;
            margin-bottom: 6px;
        }
        .upload-area p {
            color: #999;
            font-size: 13px;
        }
        .upload-area input[type="file"] {
            display: none;
        }
        .btn-upload {
            display: inline-block;
            margin-top: 16px;
            padding: 8px 24px;
            background: #1890ff;
            color: #fff;
            border: none;
            border-radius: 6px;
            font-size: 14px;
            cursor: pointer;
            transition: background 0.2s;
        }
        .btn-upload:hover { background: #096dd9; }

        /* ==================== 文件列表 ==================== */
        .file-list-section {
            background: #fff;
            border-radius: 12px;
            padding: 20px;
            margin-bottom: 24px;
            box-shadow: 0 1px 3px rgba(0,0,0,0.06);
        }
        .file-list-section h2 {
            font-size: 16px;
            margin-bottom: 16px;
            display: flex;
            align-items: center;
            gap: 8px;
        }
        .file-count {
            background: #1890ff;
            color: #fff;
            border-radius: 10px;
            padding: 1px 8px;
            font-size: 12px;
            font-weight: 500;
        }
        .file-table {
            width: 100%;
            border-collapse: collapse;
        }
        .file-table th {
            text-align: left;
            padding: 10px 12px;
            background: #fafafa;
            border-bottom: 1px solid #eee;
            font-weight: 600;
            font-size: 13px;
            color: #666;
        }
        .file-table td {
            padding: 12px;
            border-bottom: 1px solid #f0f0f0;
            font-size: 13px;
            vertical-align: middle;
        }
        .file-table tr:hover td { background: #fafbfc; }
        .file-name-cell {
            display: flex;
            align-items: center;
            gap: 8px;
        }
        .file-icon {
            width: 32px;
            height: 32px;
            border-radius: 6px;
            display: flex;
            align-items: center;
            justify-content: center;
            font-size: 12px;
            font-weight: 700;
            color: #fff;
            flex-shrink: 0;
        }
        .file-size { color: #999; }

        /* 状态标签 */
        .status-tag {
            display: inline-flex;
            align-items: center;
            gap: 4px;
            padding: 3px 10px;
            border-radius: 12px;
            font-size: 12px;
            font-weight: 500;
        }
        .status-waiting { background: #f0f0f0; color: #999; }
        .status-converting { background: #fff7e6; color: #fa8c16; }
        .status-success { background: #f6ffed; color: #52c41a; }
        .status-error { background: #fff1f0; color: #ff4d4f; }

        .error-msg {
            font-size: 12px;
            color: #ff4d4f;
            margin-top: 4px;
            max-width: 260px;
            word-break: break-all;
        }

        /* 按钮 */
        .btn-preview {
            padding: 4px 12px;
            background: #1890ff;
            color: #fff;
            border: none;
            border-radius: 4px;
            cursor: pointer;
            font-size: 12px;
            transition: background 0.2s;
        }
        .btn-preview:hover { background: #096dd9; }
        .btn-preview:disabled {
            background: #d9d9d9;
            cursor: not-allowed;
        }
        .btn-download {
            padding: 4px 12px;
            background: #52c41a;
            color: #fff;
            border: none;
            border-radius: 4px;
            cursor: pointer;
            font-size: 12px;
            margin-left: 6px;
            transition: background 0.2s;
        }
        .btn-download:hover { background: #389e0d; }

        /* 转换全部按钮 */
        .actions-bar {
            display: flex;
            justify-content: space-between;
            align-items: center;
            margin-bottom: 16px;
        }
        .btn-convert-all {
            padding: 8px 20px;
            background: #722ed1;
            color: #fff;
            border: none;
            border-radius: 6px;
            cursor: pointer;
            font-size: 14px;
            font-weight: 500;
            transition: background 0.2s;
        }
        .btn-convert-all:hover { background: #531dab; }
        .btn-convert-all:disabled { background: #d9d9d9; cursor: not-allowed; }
        .btn-clear {
            padding: 8px 16px;
            background: #fff;
            color: #666;
            border: 1px solid #d9d9d9;
            border-radius: 6px;
            cursor: pointer;
            font-size: 13px;
            transition: all 0.2s;
        }
        .btn-clear:hover { border-color: #ff4d4f; color: #ff4d4f; }

        /* 进度条 */
        .progress-bar-container {
            width: 100%;
            height: 4px;
            background: #f0f0f0;
            border-radius: 2px;
            margin-top: 8px;
            overflow: hidden;
            display: none;
        }
        .progress-bar {
            height: 100%;
            background: linear-gradient(90deg, #1890ff, #722ed1);
            border-radius: 2px;
            transition: width 0.3s;
            width: 0%;
        }

        /* ==================== 预览弹窗 ==================== */
        .modal-overlay {
            display: none;
            position: fixed;
            top: 0; left: 0;
            width: 100%; height: 100%;
            background: rgba(0,0,0,0.5);
            z-index: 1000;
            justify-content: center;
            align-items: center;
        }
        .modal-overlay.active { display: flex; }
        .modal {
            width: 95vw;
            height: 90vh;
            background: #fff;
            border-radius: 12px;
            display: flex;
            flex-direction: column;
            overflow: hidden;
            box-shadow: 0 8px 40px rgba(0,0,0,0.2);
        }
        .modal-header {
            padding: 16px 24px;
            border-bottom: 1px solid #eee;
            display: flex;
            justify-content: space-between;
            align-items: center;
            flex-shrink: 0;
        }
        .modal-header h3 {
            font-size: 16px;
            font-weight: 600;
        }
        .modal-close {
            width: 32px; height: 32px;
            border: none;
            background: #f5f5f5;
            border-radius: 50%;
            font-size: 18px;
            cursor: pointer;
            display: flex;
            align-items: center;
            justify-content: center;
            transition: background 0.2s;
        }
        .modal-close:hover { background: #ff4d4f; color: #fff; }

        .modal-body {
            flex: 1;
            display: flex;
            overflow: hidden;
        }
        .preview-pane {
            flex: 1;
            display: flex;
            flex-direction: column;
            overflow: hidden;
        }
        .preview-pane:first-child {
            border-right: 1px solid #eee;
        }
        .pane-header {
            padding: 10px 16px;
            background: #fafafa;
            border-bottom: 1px solid #eee;
            font-size: 13px;
            font-weight: 600;
            color: #666;
            flex-shrink: 0;
            display: flex;
            align-items: center;
            gap: 8px;
        }
        .pane-header .label {
            padding: 2px 8px;
            border-radius: 4px;
            font-size: 11px;
            font-weight: 600;
        }
        .label-original { background: #e6f7ff; color: #1890ff; }
        .label-markdown { background: #f6ffed; color: #52c41a; }
        .pane-content {
            flex: 1;
            overflow: auto;
            padding: 16px;
        }

        /* 原文件预览 */
        .original-preview {
            width: 100%;
            height: 100%;
        }
        .original-preview iframe {
            width: 100%;
            height: 100%;
            border: none;
        }
        .original-preview img {
            max-width: 100%;
            max-height: 100%;
            object-fit: contain;
        }
        .no-preview {
            display: flex;
            flex-direction: column;
            align-items: center;
            justify-content: center;
            height: 100%;
            color: #999;
        }
        .no-preview .icon { font-size: 48px; margin-bottom: 12px; }
        .no-preview p { font-size: 14px; }

        /* Office 预览容器 */
        .office-preview-container {
            width: 100%;
            height: 100%;
            overflow: auto;
            padding: 20px;
            background: #fff;
        }
        .office-preview-container table {
            border-collapse: collapse;
            width: 100%;
            font-size: 13px;
        }
        .office-preview-container th,
        .office-preview-container td {
            border: 1px solid #ddd;
            padding: 8px 12px;
            text-align: left;
        }
        .office-preview-container th {
            background: #f5f5f5;
            font-weight: 600;
        }
        .office-preview-container tr:nth-child(even) {
            background: #fafafa;
        }
        .office-preview-loading {
            display: flex;
            align-items: center;
            justify-content: center;
            height: 100%;
            color: #999;
            font-size: 14px;
        }
        .office-preview-loading .spinner-lg {
            display: inline-block;
            width: 24px;
            height: 24px;
            border: 3px solid #1890ff;
            border-top-color: transparent;
            border-radius: 50%;
            animation: spin 0.8s linear infinite;
            margin-right: 8px;
        }
        .sheet-tabs {
            display: flex;
            gap: 0;
            border-bottom: 2px solid #eee;
            margin-bottom: 12px;
            flex-wrap: wrap;
        }
        .sheet-tab {
            padding: 6px 16px;
            cursor: pointer;
            font-size: 12px;
            color: #666;
            border-bottom: 2px solid transparent;
            margin-bottom: -2px;
            transition: all 0.2s;
        }
        .sheet-tab:hover { color: #1890ff; }
        .sheet-tab.active {
            color: #1890ff;
            border-bottom-color: #1890ff;
            font-weight: 600;
        }

        /* Markdown 预览 */
        .markdown-body {
            line-height: 1.7;
            font-size: 14px;
        }
        .markdown-body h1 { font-size: 24px; margin: 16px 0 8px; padding-bottom: 8px; border-bottom: 1px solid #eee; }
        .markdown-body h2 { font-size: 20px; margin: 14px 0 6px; padding-bottom: 6px; border-bottom: 1px solid #f0f0f0; }
        .markdown-body h3 { font-size: 16px; margin: 12px 0 4px; }
        .markdown-body p { margin: 8px 0; }
        .markdown-body ul, .markdown-body ol { padding-left: 24px; margin: 8px 0; }
        .markdown-body li { margin: 4px 0; }
        .markdown-body table { border-collapse: collapse; margin: 12px 0; width: 100%; }
        .markdown-body th, .markdown-body td {
            border: 1px solid #ddd;
            padding: 8px 12px;
            text-align: left;
            font-size: 13px;
        }
        .markdown-body th { background: #fafafa; font-weight: 600; }
        .markdown-body tr:nth-child(even) { background: #fafafa; }
        .markdown-body code {
            background: #f5f5f5;
            padding: 2px 6px;
            border-radius: 3px;
            font-size: 13px;
            font-family: "SFMono-Regular", Consolas, "Liberation Mono", Menlo, monospace;
        }
        .markdown-body pre {
            background: #f6f8fa;
            padding: 12px 16px;
            border-radius: 6px;
            overflow-x: auto;
            margin: 12px 0;
        }
        .markdown-body pre code { background: none; padding: 0; }
        .markdown-body blockquote {
            border-left: 4px solid #ddd;
            padding-left: 16px;
            color: #666;
            margin: 8px 0;
        }
        .markdown-body hr { border: none; border-top: 1px solid #eee; margin: 16px 0; }
        .markdown-body img { max-width: 100%; }

        /* Markdown 源码 Tab */
        .pane-tabs {
            display: flex;
            gap: 0;
            flex-shrink: 0;
            background: #fafafa;
            border-bottom: 1px solid #eee;
        }
        .pane-tab {
            padding: 8px 20px;
            font-size: 13px;
            cursor: pointer;
            border-bottom: 2px solid transparent;
            color: #666;
            transition: all 0.2s;
        }
        .pane-tab:hover { color: #1890ff; }
        .pane-tab.active {
            color: #1890ff;
            border-bottom-color: #1890ff;
            font-weight: 600;
        }
        .md-source {
            font-family: "SFMono-Regular", Consolas, monospace;
            font-size: 13px;
            line-height: 1.6;
            white-space: pre-wrap;
            word-break: break-all;
            color: #333;
        }

        /* ==================== 空状态 ==================== */
        .empty-state {
            text-align: center;
            padding: 40px;
            color: #999;
        }
        .empty-state .icon { font-size: 40px; margin-bottom: 8px; }

        /* ==================== 加载动画 ==================== */
        .spinner {
            display: inline-block;
            width: 14px; height: 14px;
            border: 2px solid #fa8c16;
            border-top-color: transparent;
            border-radius: 50%;
            animation: spin 0.8s linear infinite;
        }
        @keyframes spin { to { transform: rotate(360deg); } }

        /* ==================== 响应式 ==================== */
        @media (max-width: 768px) {
            .modal { width: 100vw; height: 100vh; border-radius: 0; }
            .modal-body { flex-direction: column; }
            .preview-pane:first-child { border-right: none; border-bottom: 1px solid #eee; }
        }
    </style>
</head>
<body>

<div class="container">
    <!-- 标题 -->
    <div class="header">
        <h1>File2Markdown</h1>
        <p>上传文件，一键转换为 Markdown 格式 —— 适用于 RAG 知识库构建</p>
        <div class="supported-types" id="supportedTypes"></div>
    </div>

    <!-- 上传区域 -->
    <div class="upload-area" id="uploadArea">
        <div class="upload-icon">📁</div>
        <h3>拖拽文件到此处，或点击选择文件</h3>
        <p>支持同时上传多个文件，单个文件最大 100MB</p>
        <button class="btn-upload" onclick="document.getElementById('fileInput').click()">选择文件</button>
        <input type="file" id="fileInput" multiple>
    </div>

    <!-- 文件列表 -->
    <div class="file-list-section" id="fileListSection" style="display:none;">
        <div class="actions-bar">
            <h2>文件列表 <span class="file-count" id="fileCount">0</span></h2>
            <div>
                <button class="btn-clear" onclick="clearAll()">清空列表</button>
                <button class="btn-convert-all" id="btnConvertAll" onclick="convertAll()">开始转换</button>
            </div>
        </div>
        <div class="progress-bar-container" id="progressContainer">
            <div class="progress-bar" id="progressBar"></div>
        </div>
        <table class="file-table">
            <thead>
                <tr>
                    <th style="width:5%">#</th>
                    <th style="width:30%">文件名</th>
                    <th style="width:10%">大小</th>
                    <th style="width:10%">类型</th>
                    <th style="width:15%">状态</th>
                    <th style="width:10%">耗时</th>
                    <th style="width:20%">操作</th>
                </tr>
            </thead>
            <tbody id="fileTableBody"></tbody>
        </table>
    </div>
</div>

<!-- 预览弹窗 -->
<div class="modal-overlay" id="previewModal">
    <div class="modal">
        <div class="modal-header">
            <h3 id="previewTitle">文件预览</h3>
            <button class="modal-close" onclick="closePreview()">✕</button>
        </div>
        <div class="modal-body">
            <!-- 左侧: 原文件预览 -->
            <div class="preview-pane">
                <div class="pane-header">
                    <span class="label label-original">原始文件</span>
                    <span id="previewOriginalName"></span>
                </div>
                <div class="pane-content" id="originalPreviewContent"></div>
            </div>
            <!-- 右侧: Markdown 预览 -->
            <div class="preview-pane">
                <div class="pane-header">
                    <span class="label label-markdown">Markdown</span>
                    <span id="previewMdInfo"></span>
                </div>
                <div class="pane-tabs">
                    <div class="pane-tab active" onclick="switchMdTab('rendered', this)">渲染预览</div>
                    <div class="pane-tab" onclick="switchMdTab('source', this)">Markdown 源码</div>
                </div>
                <div class="pane-content" id="mdPreviewContent"></div>
            </div>
        </div>
    </div>
</div>

<script>
    // ==================== 全局状态 ====================
    const fileList = []; // { id, file, status, result, error }
    let convertedCount = 0;

    // 文件类型颜色映射
    const typeColors = {
        doc: '#2b579a', docx: '#2b579a',
        xls: '#217346', xlsx: '#217346',
        ppt: '#d24726', pptx: '#d24726',
        pdf: '#e44d26', csv: '#217346',
        txt: '#666', json: '#f7df1e',
        jpg: '#ff6b6b', jpeg: '#ff6b6b', png: '#4ecdc4',
        eml: '#9b59b6', html: '#e44d26', htm: '#e44d26',
    };

    // ==================== 初始化 ====================
    document.addEventListener('DOMContentLoaded', () => {
        loadSupportedTypes();
        setupUploadArea();
        setupMarked();
    });

    function setupMarked() {
        marked.setOptions({
            highlight: function(code, lang) {
                if (lang && hljs.getLanguage(lang)) {
                    return hljs.highlight(code, { language: lang }).value;
                }
                return hljs.highlightAuto(code).value;
            },
            breaks: true,
            gfm: true
        });
    }

    async function loadSupportedTypes() {
        try {
            const resp = await fetch('/api/v1/convert/supported-types');
            const data = await resp.json();
            const container = document.getElementById('supportedTypes');
            if (data.types) {
                container.innerHTML = data.types.map(t => `<span class="type-tag">.${t}</span>`).join('');
            }
        } catch (e) {
            console.warn('加载支持类型失败', e);
        }
    }

    // ==================== 上传区域 ====================
    function setupUploadArea() {
        const area = document.getElementById('uploadArea');
        const input = document.getElementById('fileInput');

        // 拖拽
        area.addEventListener('dragover', (e) => {
            e.preventDefault();
            area.classList.add('dragover');
        });
        area.addEventListener('dragleave', () => {
            area.classList.remove('dragover');
        });
        area.addEventListener('drop', (e) => {
            e.preventDefault();
            area.classList.remove('dragover');
            handleFiles(e.dataTransfer.files);
        });

        // 点击
        area.addEventListener('click', (e) => {
            if (e.target.tagName !== 'BUTTON') {
                input.click();
            }
        });
        input.addEventListener('change', () => {
            handleFiles(input.files);
            input.value = '';
        });
    }

    function handleFiles(files) {
        if (!files || files.length === 0) return;
        for (const file of files) {
            const id = Date.now() + '_' + Math.random().toString(36).substr(2, 6);
            fileList.push({ id, file, status: 'waiting', result: null, error: null });
        }
        renderFileList();
    }

    // ==================== 文件列表渲染 ====================
    function renderFileList() {
        const section = document.getElementById('fileListSection');
        const tbody = document.getElementById('fileTableBody');
        const countEl = document.getElementById('fileCount');

        if (fileList.length === 0) {
            section.style.display = 'none';
            return;
        }
        section.style.display = 'block';
        countEl.textContent = fileList.length;

        tbody.innerHTML = fileList.map((item, idx) => {
            const ext = getExtension(item.file.name);
            const color = typeColors[ext] || '#999';
            const size = formatSize(item.file.size);

            let statusHtml = '';
            let actionsHtml = '';
            let timeHtml = '-';

            switch (item.status) {
                case 'waiting':
                    statusHtml = '<span class="status-tag status-waiting">⏳ 等待转换</span>';
                    break;
                case 'converting':
                    statusHtml = '<span class="status-tag status-converting"><span class="spinner"></span> 转换中</span>';
                    break;
                case 'success':
                    statusHtml = '<span class="status-tag status-success">✅ 转换成功</span>';
                    timeHtml = item.result?.convertTimeMs ? `${item.result.convertTimeMs}ms` : '-';
                    actionsHtml = `
                        <button class="btn-preview" onclick="openPreview('${item.id}')">预览</button>
                        <button class="btn-download" onclick="downloadMd('${item.id}')">下载 .md</button>
                    `;
                    break;
                case 'error':
                    statusHtml = `
                        <span class="status-tag status-error">❌ 转换失败</span>
                        <div class="error-msg">${item.error || '未知错误'}</div>
                    `;
                    break;
            }

            return `
                <tr>
                    <td>${idx + 1}</td>
                    <td>
                        <div class="file-name-cell">
                            <div class="file-icon" style="background:${color}">${ext.toUpperCase().substring(0, 4)}</div>
                            <span title="${item.file.name}">${truncate(item.file.name, 40)}</span>
                        </div>
                    </td>
                    <td class="file-size">${size}</td>
                    <td><span class="type-tag">.${ext}</span></td>
                    <td>${statusHtml}</td>
                    <td class="file-size">${timeHtml}</td>
                    <td>${actionsHtml}</td>
                </tr>
            `;
        }).join('');
    }

    // ==================== 转换逻辑 ====================
    async function convertAll() {
        const btn = document.getElementById('btnConvertAll');
        const progressContainer = document.getElementById('progressContainer');
        const progressBar = document.getElementById('progressBar');

        const pendingItems = fileList.filter(f => f.status === 'waiting' || f.status === 'error');
        if (pendingItems.length === 0) return;

        btn.disabled = true;
        btn.textContent = '转换中...';
        progressContainer.style.display = 'block';
        convertedCount = 0;

        const total = pendingItems.length;

        for (const item of pendingItems) {
            item.status = 'converting';
            item.error = null;
            renderFileList();

            try {
                const formData = new FormData();
                formData.append('file', item.file);

                const resp = await fetch('/api/v1/convert', {
                    method: 'POST',
                    body: formData
                });

                const data = await resp.json();

                if (resp.ok && data.success) {
                    item.status = 'success';
                    item.result = data;
                } else {
                    item.status = 'error';
                    item.error = data.message || `HTTP ${resp.status}`;
                }
            } catch (e) {
                item.status = 'error';
                item.error = e.message || '网络错误';
            }

            convertedCount++;
            progressBar.style.width = Math.round((convertedCount / total) * 100) + '%';
            renderFileList();
        }

        btn.disabled = false;
        btn.textContent = '开始转换';
        setTimeout(() => {
            progressContainer.style.display = 'none';
            progressBar.style.width = '0%';
        }, 1500);
    }

    // ==================== 预览 ====================
    function openPreview(id) {
        const item = fileList.find(f => f.id === id);
        if (!item || !item.result) return;

        const modal = document.getElementById('previewModal');
        document.getElementById('previewTitle').textContent = `预览: ${item.file.name}`;
        document.getElementById('previewOriginalName').textContent = item.file.name;
        document.getElementById('previewMdInfo').textContent =
            `${(item.result.markdown || '').length} 字符 | 转换耗时 ${item.result.convertTimeMs || 0}ms`;

        // 左侧: 原文件预览
        renderOriginalPreview(item);

        // 右侧: Markdown 预览 (默认渲染视图)
        renderMdPreview(item.result.markdown, 'rendered');

        // 重置 tab 状态
        document.querySelectorAll('.pane-tab').forEach((tab, i) => {
            tab.classList.toggle('active', i === 0);
        });

        // 保存当前预览的 markdown 到全局供 tab 切换使用
        window._currentPreviewMd = item.result.markdown;

        modal.classList.add('active');
        document.body.style.overflow = 'hidden';
    }

    function closePreview() {
        document.getElementById('previewModal').classList.remove('active');
        document.body.style.overflow = '';
        // 清理 blob URL
        const originalContent = document.getElementById('originalPreviewContent');
        const iframe = originalContent.querySelector('iframe');
        if (iframe && iframe.src.startsWith('blob:')) {
            URL.revokeObjectURL(iframe.src);
        }
        const img = originalContent.querySelector('img');
        if (img && img.src.startsWith('blob:')) {
            URL.revokeObjectURL(img.src);
        }
    }

    function renderOriginalPreview(item) {
        const container = document.getElementById('originalPreviewContent');
        const ext = getExtension(item.file.name);
        const fileUrl = URL.createObjectURL(item.file);

        if (ext === 'pdf') {
            container.innerHTML = `<div class="original-preview"><iframe src="${fileUrl}"></iframe></div>`;
        } else if (['jpg', 'jpeg', 'png', 'gif', 'bmp', 'webp'].includes(ext)) {
            container.innerHTML = `<div class="original-preview" style="display:flex;align-items:center;justify-content:center;height:100%;">
                <img src="${fileUrl}" alt="${item.file.name}">
            </div>`;
        } else if (['html', 'htm'].includes(ext)) {
            container.innerHTML = `<div class="original-preview"><iframe src="${fileUrl}" sandbox="allow-same-origin"></iframe></div>`;
        } else if (['txt', 'csv', 'json', 'md'].includes(ext)) {
            // 纯文本类可以读取内容展示
            const reader = new FileReader();
            reader.onload = (e) => {
                const text = e.target.result;
                container.innerHTML = `<pre style="white-space:pre-wrap;word-break:break-all;font-size:13px;line-height:1.6;font-family:Consolas,monospace;">${escapeHtml(text)}</pre>`;
            };
            reader.readAsText(item.file);
        } else if (ext === 'docx') {
            // ===== DOCX 预览: 使用 mammoth.js =====
            renderDocxPreview(item.file, container);
        } else if (['xlsx', 'xls'].includes(ext)) {
            // ===== Excel 预览: 使用 SheetJS =====
            renderExcelPreview(item.file, container);
        } else if (['pptx', 'ppt'].includes(ext)) {
            // ===== PPT 预览: 显示提取的文本内容 =====
            renderPptPreview(item, container, ext);
        } else if (ext === 'doc') {
            // ===== DOC 预览: 显示转换后的文本摘要 =====
            renderDocPreview(item, container);
        } else {
            // 其他未知类型
            const color = typeColors[ext] || '#999';
            container.innerHTML = `
                <div class="no-preview">
                    <div class="file-icon" style="background:${color};width:64px;height:64px;font-size:20px;border-radius:12px;">${ext.toUpperCase()}</div>
                    <p style="margin-top:16px;font-size:15px;font-weight:600;">${item.file.name}</p>
                    <p style="margin-top:8px;">此文件类型不支持浏览器内直接预览</p>
                    <p style="margin-top:4px;font-size:12px;color:#bbb;">文件大小: ${formatSize(item.file.size)}</p>
                </div>
            `;
        }
    }

    // ===== DOCX 预览 (mammoth.js) =====
    async function renderDocxPreview(file, container) {
        container.innerHTML = `<div class="office-preview-loading"><span class="spinner-lg"></span> 正在解析 DOCX 文件...</div>`;

        try {
            const arrayBuffer = await file.arrayBuffer();
            const result = await mammoth.convertToHtml({ arrayBuffer: arrayBuffer }, {
                styleMap: [
                    "p[style-name='Heading 1'] => h1:fresh",
                    "p[style-name='Heading 2'] => h2:fresh",
                    "p[style-name='Heading 3'] => h3:fresh",
                    "p[style-name='Heading 4'] => h4:fresh",
                ]
            });
            container.innerHTML = `<div class="office-preview-container">${result.value}</div>`;

            // 如果有警告信息
            if (result.messages && result.messages.length > 0) {
                console.log('Mammoth warnings:', result.messages);
            }
        } catch (e) {
            console.error('DOCX preview failed:', e);
            container.innerHTML = `
                <div class="no-preview">
                    <div class="icon">📄</div>
                    <p style="margin-top:8px;font-weight:600;">DOCX 预览加载失败</p>
                    <p style="margin-top:4px;font-size:12px;color:#bbb;">${e.message || '未知错误'}</p>
                    <p style="margin-top:8px;font-size:13px;">请查看右侧的 Markdown 转换结果</p>
                </div>
            `;
        }
    }

    // ===== Excel 预览 (SheetJS) =====
    async function renderExcelPreview(file, container) {
        container.innerHTML = `<div class="office-preview-loading"><span class="spinner-lg"></span> 正在解析 Excel 文件...</div>`;

        try {
            const arrayBuffer = await file.arrayBuffer();
            const workbook = XLSX.read(arrayBuffer, { type: 'array' });
            const sheetNames = workbook.SheetNames;

            if (sheetNames.length === 0) {
                container.innerHTML = `<div class="no-preview"><p>Excel 文件为空</p></div>`;
                return;
            }

            // 构建 Sheet 标签页 + 表格内容
            let html = '<div class="office-preview-container">';

            // Sheet 标签
            if (sheetNames.length > 1) {
                html += '<div class="sheet-tabs">';
                sheetNames.forEach((name, idx) => {
                    html += `<div class="sheet-tab ${idx === 0 ? 'active' : ''}" 
                                 onclick="switchSheetTab(${idx}, this)">${escapeHtml(name)}</div>`;
                });
                html += '</div>';
            }

            // 每个 Sheet 的表格
            sheetNames.forEach((name, idx) => {
                const sheet = workbook.Sheets[name];
                const tableHtml = XLSX.utils.sheet_to_html(sheet, { id: `sheet-table-${idx}` });
                html += `<div class="sheet-content" id="sheet-content-${idx}" style="${idx > 0 ? 'display:none;' : ''}">`;
                html += tableHtml;
                html += '</div>';
            });

            html += '</div>';
            container.innerHTML = html;

        } catch (e) {
            console.error('Excel preview failed:', e);
            container.innerHTML = `
                <div class="no-preview">
                    <div class="icon">📊</div>
                    <p style="margin-top:8px;font-weight:600;">Excel 预览加载失败</p>
                    <p style="margin-top:4px;font-size:12px;color:#bbb;">${e.message || '未知错误'}</p>
                    <p style="margin-top:8px;font-size:13px;">请查看右侧的 Markdown 转换结果</p>
                </div>
            `;
        }
    }

    // Sheet 标签切换
    function switchSheetTab(idx, tabEl) {
        // 切换标签样式
        document.querySelectorAll('.sheet-tab').forEach(t => t.classList.remove('active'));
        tabEl.classList.add('active');
        // 切换内容
        document.querySelectorAll('.sheet-content').forEach((el, i) => {
            el.style.display = i === idx ? '' : 'none';
        });
    }

    // ===== PPT 预览 =====
    function renderPptPreview(item, container, ext) {
        // PPT/PPTX 无法在浏览器中直接渲染, 但我们可以展示文本摘要
        const markdown = item.result ? item.result.markdown : '';
        if (markdown) {
            container.innerHTML = `
                <div class="office-preview-container">
                    <div style="text-align:center;padding:12px;background:#fff7e6;border-radius:8px;margin-bottom:16px;">
                        <span style="color:#fa8c16;font-weight:600;">📊 PPT 内容预览</span>
                        <span style="color:#999;font-size:12px;margin-left:8px;">基于转换结果渲染</span>
                    </div>
                    <div class="markdown-body">${marked.parse(markdown)}</div>
                </div>
            `;
            // 高亮代码
            container.querySelectorAll('pre code').forEach(block => hljs.highlightElement(block));
        } else {
            const color = typeColors[ext] || '#d24726';
            container.innerHTML = `
                <div class="no-preview">
                    <div class="file-icon" style="background:${color};width:64px;height:64px;font-size:20px;border-radius:12px;">${ext.toUpperCase()}</div>
                    <p style="margin-top:16px;font-size:15px;font-weight:600;">${item.file.name}</p>
                    <p style="margin-top:8px;">PPT 文件暂不支持实时预览</p>
                    <p style="margin-top:4px;font-size:12px;color:#bbb;">请查看右侧的 Markdown 转换结果</p>
                </div>
            `;
        }
    }

    // ===== DOC 预览 =====
    function renderDocPreview(item, container) {
        const markdown = item.result ? item.result.markdown : '';
        if (markdown) {
            container.innerHTML = `
                <div class="office-preview-container">
                    <div style="text-align:center;padding:12px;background:#e6f7ff;border-radius:8px;margin-bottom:16px;">
                        <span style="color:#1890ff;font-weight:600;">📝 DOC 内容预览</span>
                        <span style="color:#999;font-size:12px;margin-left:8px;">基于转换结果渲染</span>
                    </div>
                    <div class="markdown-body">${marked.parse(markdown)}</div>
                </div>
            `;
            container.querySelectorAll('pre code').forEach(block => hljs.highlightElement(block));
            // 渲染数学公式
            renderMathInElement(container);
        } else {
            container.innerHTML = `
                <div class="no-preview">
                    <div class="file-icon" style="background:#2b579a;width:64px;height:64px;font-size:20px;border-radius:12px;">DOC</div>
                    <p style="margin-top:16px;font-size:15px;font-weight:600;">${item.file.name}</p>
                    <p style="margin-top:8px;">DOC 格式暂不支持浏览器实时预览</p>
                    <p style="margin-top:4px;font-size:12px;color:#bbb;">请查看右侧的 Markdown 转换结果</p>
                </div>
            `;
        }
    }

    function renderMdPreview(markdown, mode) {
        const container = document.getElementById('mdPreviewContent');
        if (mode === 'rendered') {
            container.innerHTML = `<div class="markdown-body">${marked.parse(markdown || '')}</div>`;
            // 高亮代码块
            container.querySelectorAll('pre code').forEach(block => hljs.highlightElement(block));
            // 渲染 LaTeX 数学公式
            renderMathInElement(container);
        } else {
            container.innerHTML = `<div class="md-source">${escapeHtml(markdown || '')}</div>`;
        }
    }

    /**
     * 使用 KaTeX 渲染元素内的数学公式
     */
    function renderKatexMath(element) {
        if (typeof window.renderMathInElement === 'function' && typeof katex !== 'undefined') {
            try {
                window.renderMathInElement(element, {
                    delimiters: [
                        {left: '$$', right: '$$', display: true},
                        {left: '$', right: '$', display: false},
                        {left: '\\(', right: '\\)', display: false},
                        {left: '\\[', right: '\\]', display: true}
                    ],
                    throwOnError: false,
                    errorColor: '#cc0000'
                });
            } catch (e) {
                console.warn('KaTeX 渲染失败:', e);
            }
        }
    }

    function switchMdTab(mode, tabEl) {
        document.querySelectorAll('.pane-tab').forEach(t => t.classList.remove('active'));
        tabEl.classList.add('active');
        renderMdPreview(window._currentPreviewMd, mode);
    }

    // ==================== 下载 Markdown ====================
    function downloadMd(id) {
        const item = fileList.find(f => f.id === id);
        if (!item || !item.result) return;

        const mdContent = item.result.markdown || '';
        const blob = new Blob([mdContent], { type: 'text/markdown;charset=utf-8' });
        const url = URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = item.file.name.replace(/\.[^.]+$/, '') + '.md';
        document.body.appendChild(a);
        a.click();
        document.body.removeChild(a);
        URL.revokeObjectURL(url);
    }

    // ==================== 工具函数 ====================
    function clearAll() {
        fileList.length = 0;
        renderFileList();
    }

    function getExtension(name) {
        return (name || '').split('.').pop().toLowerCase();
    }

    function formatSize(bytes) {
        if (bytes < 1024) return bytes + ' B';
        if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB';
        return (bytes / (1024 * 1024)).toFixed(1) + ' MB';
    }

    function truncate(str, len) {
        return str.length > len ? str.substring(0, len - 3) + '...' : str;
    }

    function escapeHtml(str) {
        const div = document.createElement('div');
        div.textContent = str;
        return div.innerHTML;
    }

    // ESC 关闭弹窗
    document.addEventListener('keydown', (e) => {
        if (e.key === 'Escape') closePreview();
    });
    // 点击遮罩关闭
    document.getElementById('previewModal').addEventListener('click', (e) => {
        if (e.target === e.currentTarget) closePreview();
    });
</script>

</body>
</html>

```

Now update all the calls to use the new function name:

```html
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>File2Markdown - 文件转 Markdown 服务</title>
    <link rel="icon" type="image/svg+xml" href="/favicon.svg">
    <!-- Marked.js: Markdown 渲染 -->
    <script src="https://cdn.jsdelivr.net/npm/marked/marked.min.js"></script>
    <!-- highlight.js: 代码高亮 -->
    <link rel="stylesheet" href="https://cdn.jsdelivr.net/gh/highlightjs/cdn-release@11.9.0/build/styles/github.min.css">
    <script src="https://cdn.jsdelivr.net/gh/highlightjs/cdn-release@11.9.0/build/highlight.min.js"></script>
    <!-- KaTeX: LaTeX 数学公式渲染 -->
    <link rel="stylesheet" href="https://cdn.jsdelivr.net/npm/katex@0.16.9/dist/katex.min.css">
    <script src="https://cdn.jsdelivr.net/npm/katex@0.16.9/dist/katex.min.js"></script>
    <script src="https://cdn.jsdelivr.net/npm/katex@0.16.9/dist/contrib/auto-render.min.js"></script>
    <!-- Mammoth.js: DOCX 预览 -->
    <script src="https://cdn.jsdelivr.net/npm/mammoth@1.6.0/mammoth.browser.min.js"></script>
    <!-- SheetJS: XLSX/XLS 预览 -->
    <script src="https://cdn.jsdelivr.net/npm/xlsx@0.18.5/dist/xlsx.full.min.js"></script>
    <style>
        /* ==================== 全局样式 ==================== */
        * { margin: 0; padding: 0; box-sizing: border-box; }
        body {
            font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, "Helvetica Neue", Arial, "Noto Sans SC", sans-serif;
            background: #f0f2f5;
            color: #333;
            min-height: 100vh;
        }
        .container {
            max-width: 1200px;
            margin: 0 auto;
            padding: 24px;
        }

        /* ==================== 顶部标题 ==================== */
        .header {
            text-align: center;
            padding: 32px 0 16px;
        }
        .header h1 {
            font-size: 28px;
            color: #1a1a2e;
            font-weight: 700;
        }
        .header p {
            color: #666;
            margin-top: 8px;
            font-size: 14px;
        }
        .supported-types {
            display: flex;
            flex-wrap: wrap;
            justify-content: center;
            gap: 6px;
            margin-top: 12px;
        }
        .type-tag {
            display: inline-block;
            padding: 2px 10px;
            background: #e8f4fd;
            color: #1890ff;
            border-radius: 12px;
            font-size: 12px;
            font-weight: 500;
        }

        /* ==================== 上传区域 ==================== */
        .upload-area {
            margin: 24px 0;
            border: 2px dashed #d0d5dd;
            border-radius: 12px;
            padding: 48px 24px;
            text-align: center;
            background: #fff;
            cursor: pointer;
            transition: all 0.3s;
            position: relative;
        }
        .upload-area:hover, .upload-area.dragover {
            border-color: #1890ff;
            background: #f0f7ff;
        }
        .upload-area.dragover {
            transform: scale(1.01);
        }
        .upload-icon {
            font-size: 48px;
            margin-bottom: 12px;
        }
        .upload-area h3 {
            font-size: 16px;
            color: #333;
            margin-bottom: 6px;
        }
        .upload-area p {
            color: #999;
            font-size: 13px;
        }
        .upload-area input[type="file"] {
            display: none;
        }
        .btn-upload {
            display: inline-block;
            margin-top: 16px;
            padding: 8px 24px;
            background: #1890ff;
            color: #fff;
            border: none;
            border-radius: 6px;
            font-size: 14px;
            cursor: pointer;
            transition: background 0.2s;
        }
        .btn-upload:hover { background: #096dd9; }

        /* ==================== 文件列表 ==================== */
        .file-list-section {
            background: #fff;
            border-radius: 12px;
            padding: 20px;
            margin-bottom: 24px;
            box-shadow: 0 1px 3px rgba(0,0,0,0.06);
        }
        .file-list-section h2 {
            font-size: 16px;
            margin-bottom: 16px;
            display: flex;
            align-items: center;
            gap: 8px;
        }
        .file-count {
            background: #1890ff;
            color: #fff;
            border-radius: 10px;
            padding: 1px 8px;
            font-size: 12px;
            font-weight: 500;
        }
        .file-table {
            width: 100%;
            border-collapse: collapse;
        }
        .file-table th {
            text-align: left;
            padding: 10px 12px;
            background: #fafafa;
            border-bottom: 1px solid #eee;
            font-weight: 600;
            font-size: 13px;
            color: #666;
        }
        .file-table td {
            padding: 12px;
            border-bottom: 1px solid #f0f0f0;
            font-size: 13px;
            vertical-align: middle;
        }
        .file-table tr:hover td { background: #fafbfc; }
        .file-name-cell {
            display: flex;
            align-items: center;
            gap: 8px;
        }
        .file-icon {
            width: 32px;
            height: 32px;
            border-radius: 6px;
            display: flex;
            align-items: center;
            justify-content: center;
            font-size: 12px;
            font-weight: 700;
            color: #fff;
            flex-shrink: 0;
        }
        .file-size { color: #999; }

        /* 状态标签 */
        .status-tag {
            display: inline-flex;
            align-items: center;
            gap: 4px;
            padding: 3px 10px;
            border-radius: 12px;
            font-size: 12px;
            font-weight: 500;
        }
        .status-waiting { background: #f0f0f0; color: #999; }
        .status-converting { background: #fff7e6; color: #fa8c16; }
        .status-success { background: #f6ffed; color: #52c41a; }
        .status-error { background: #fff1f0; color: #ff4d4f; }

        .error-msg {
            font-size: 12px;
            color: #ff4d4f;
            margin-top: 4px;
            max-width: 260px;
            word-break: break-all;
        }

        /* 按钮 */
        .btn-preview {
            padding: 4px 12px;
            background: #1890ff;
            color: #fff;
            border: none;
            border-radius: 4px;
            cursor: pointer;
            font-size: 12px;
            transition: background 0.2s;
        }
        .btn-preview:hover { background: #096dd9; }
        .btn-preview:disabled {
            background: #d9d9d9;
            cursor: not-allowed;
        }
        .btn-download {
            padding: 4px 12px;
            background: #52c41a;
            color: #fff;
            border: none;
            border-radius: 4px;
            cursor: pointer;
            font-size: 12px;
            margin-left: 6px;
            transition: background 0.2s;
        }
        .btn-download:hover { background: #389e0d; }

        /* 转换全部按钮 */
        .actions-bar {
            display: flex;
            justify-content: space-between;
            align-items: center;
            margin-bottom: 16px;
        }
        .btn-convert-all {
            padding: 8px 20px;
            background: #722ed1;
            color: #fff;
            border: none;
            border-radius: 6px;
            cursor: pointer;
            font-size: 14px;
            font-weight: 500;
            transition: background 0.2s;
        }
        .btn-convert-all:hover { background: #531dab; }
        .btn-convert-all:disabled { background: #d9d9d9; cursor: not-allowed; }
        .btn-clear {
            padding: 8px 16px;
            background: #fff;
            color: #666;
            border: 1px solid #d9d9d9;
            border-radius: 6px;
            cursor: pointer;
            font-size: 13px;
            transition: all 0.2s;
        }
        .btn-clear:hover { border-color: #ff4d4f; color: #ff4d4f; }

        /* 进度条 */
        .progress-bar-container {
            width: 100%;
            height: 4px;
            background: #f0f0f0;
            border-radius: 2px;
            margin-top: 8px;
            overflow: hidden;
            display: none;
        }
        .progress-bar {
            height: 100%;
            background: linear-gradient(90deg, #1890ff, #722ed1);
            border-radius: 2px;
            transition: width 0.3s;
            width: 0%;
        }

        /* ==================== 预览弹窗 ==================== */
        .modal-overlay {
            display: none;
            position: fixed;
            top: 0; left: 0;
            width: 100%; height: 100%;
            background: rgba(0,0,0,0.5);
            z-index: 1000;
            justify-content: center;
            align-items: center;
        }
        .modal-overlay.active { display: flex; }
        .modal {
            width: 95vw;
            height: 90vh;
            background: #fff;
            border-radius: 12px;
            display: flex;
            flex-direction: column;
            overflow: hidden;
            box-shadow: 0 8px 40px rgba(0,0,0,0.2);
        }
        .modal-header {
            padding: 16px 24px;
            border-bottom: 1px solid #eee;
            display: flex;
            justify-content: space-between;
            align-items: center;
            flex-shrink: 0;
        }
        .modal-header h3 {
            font-size: 16px;
            font-weight: 600;
        }
        .modal-close {
            width: 32px; height: 32px;
            border: none;
            background: #f5f5f5;
            border-radius: 50%;
            font-size: 18px;
            cursor: pointer;
            display: flex;
            align-items: center;
            justify-content: center;
            transition: background 0.2s;
        }
        .modal-close:hover { background: #ff4d4f; color: #fff; }

        .modal-body {
            flex: 1;
            display: flex;
            overflow: hidden;
        }
        .preview-pane {
            flex: 1;
            display: flex;
            flex-direction: column;
            overflow: hidden;
        }
        .preview-pane:first-child {
            border-right: 1px solid #eee;
        }
        .pane-header {
            padding: 10px 16px;
            background: #fafafa;
            border-bottom: 1px solid #eee;
            font-size: 13px;
            font-weight: 600;
            color: #666;
            flex-shrink: 0;
            display: flex;
            align-items: center;
            gap: 8px;
        }
        .pane-header .label {
            padding: 2px 8px;
            border-radius: 4px;
            font-size: 11px;
            font-weight: 600;
        }
        .label-original { background: #e6f7ff; color: #1890ff; }
        .label-markdown { background: #f6ffed; color: #52c41a; }
        .pane-content {
            flex: 1;
            overflow: auto;
            padding: 16px;
        }

        /* 原文件预览 */
        .original-preview {
            width: 100%;
            height: 100%;
        }
        .original-preview iframe {
            width: 100%;
            height: 100%;
            border: none;
        }
        .original-preview img {
            max-width: 100%;
            max-height: 100%;
            object-fit: contain;
        }
        .no-preview {
            display: flex;
            flex-direction: column;
            align-items: center;
            justify-content: center;
            height: 100%;
            color: #999;
        }
        .no-preview .icon { font-size: 48px; margin-bottom: 12px; }
        .no-preview p { font-size: 14px; }

        /* Office 预览容器 */
        .office-preview-container {
            width: 100%;
            height: 100%;
            overflow: auto;
            padding: 20px;
            background: #fff;
        }
        .office-preview-container table {
            border-collapse: collapse;
            width: 100%;
            font-size: 13px;
        }
        .office-preview-container th,
        .office-preview-container td {
            border: 1px solid #ddd;
            padding: 8px 12px;
            text-align: left;
        }
        .office-preview-container th {
            background: #f5f5f5;
            font-weight: 600;
        }
        .office-preview-container tr:nth-child(even) {
            background: #fafafa;
        }
        .office-preview-loading {
            display: flex;
            align-items: center;
            justify-content: center;
            height: 100%;
            color: #999;
            font-size: 14px;
        }
        .office-preview-loading .spinner-lg {
            display: inline-block;
            width: 24px;
            height: 24px;
            border: 3px solid #1890ff;
            border-top-color: transparent;
            border-radius: 50%;
            animation: spin 0.8s linear infinite;
            margin-right: 8px;
        }
        .sheet-tabs {
            display: flex;
            gap: 0;
            border-bottom: 2px solid #eee;
            margin-bottom: 12px;
            flex-wrap: wrap;
        }
        .sheet-tab {
            padding: 6px 16px;
            cursor: pointer;
            font-size: 12px;
            color: #666;
            border-bottom: 2px solid transparent;
            margin-bottom: -2px;
            transition: all 0.2s;
        }
        .sheet-tab:hover { color: #1890ff; }
        .sheet-tab.active {
            color: #1890ff;
            border-bottom-color: #1890ff;
            font-weight: 600;
        }

        /* Markdown 预览 */
        .markdown-body {
            line-height: 1.7;
            font-size: 14px;
        }
        .markdown-body h1 { font-size: 24px; margin: 16px 0 8px; padding-bottom: 8px; border-bottom: 1px solid #eee; }
        .markdown-body h2 { font-size: 20px; margin: 14px 0 6px; padding-bottom: 6px; border-bottom: 1px solid #f0f0f0; }
        .markdown-body h3 { font-size: 16px; margin: 12px 0 4px; }
        .markdown-body p { margin: 8px 0; }
        .markdown-body ul, .markdown-body ol { padding-left: 24px; margin: 8px 0; }
        .markdown-body li { margin: 4px 0; }
        .markdown-body table { border-collapse: collapse; margin: 12px 0; width: 100%; }
        .markdown-body th, .markdown-body td {
            border: 1px solid #ddd;
            padding: 8px 12px;
            text-align: left;
            font-size: 13px;
        }
        .markdown-body th { background: #fafafa; font-weight: 600; }
        .markdown-body tr:nth-child(even) { background: #fafafa; }
        .markdown-body code {
            background: #f5f5f5;
            padding: 2px 6px;
            border-radius: 3px;
            font-size: 13px;
            font-family: "SFMono-Regular", Consolas, "Liberation Mono", Menlo, monospace;
        }
        .markdown-body pre {
            background: #f6f8fa;
            padding: 12px 16px;
            border-radius: 6px;
            overflow-x: auto;
            margin: 12px 0;
        }
        .markdown-body pre code { background: none; padding: 0; }
        .markdown-body blockquote {
            border-left: 4px solid #ddd;
            padding-left: 16px;
            color: #666;
            margin: 8px 0;
        }
        .markdown-body hr { border: none; border-top: 1px solid #eee; margin: 16px 0; }
        .markdown-body img { max-width: 100%; }

        /* Markdown 源码 Tab */
        .pane-tabs {
            display: flex;
            gap: 0;
            flex-shrink: 0;
            background: #fafafa;
            border-bottom: 1px solid #eee;
        }
        .pane-tab {
            padding: 8px 20px;
            font-size: 13px;
            cursor: pointer;
            border-bottom: 2px solid transparent;
            color: #666;
            transition: all 0.2s;
        }
        .pane-tab:hover { color: #1890ff; }
        .pane-tab.active {
            color: #1890ff;
            border-bottom-color: #1890ff;
            font-weight: 600;
        }
        .md-source {
            font-family: "SFMono-Regular", Consolas, monospace;
            font-size: 13px;
            line-height: 1.6;
            white-space: pre-wrap;
            word-break: break-all;
            color: #333;
        }

        /* ==================== 空状态 ==================== */
        .empty-state {
            text-align: center;
            padding: 40px;
            color: #999;
        }
        .empty-state .icon { font-size: 40px; margin-bottom: 8px; }

        /* ==================== 加载动画 ==================== */
        .spinner {
            display: inline-block;
            width: 14px; height: 14px;
            border: 2px solid #fa8c16;
            border-top-color: transparent;
            border-radius: 50%;
            animation: spin 0.8s linear infinite;
        }
        @keyframes spin { to { transform: rotate(360deg); } }

        /* ==================== 响应式 ==================== */
        @media (max-width: 768px) {
            .modal { width: 100vw; height: 100vh; border-radius: 0; }
            .modal-body { flex-direction: column; }
            .preview-pane:first-child { border-right: none; border-bottom: 1px solid #eee; }
        }
    </style>
</head>
<body>

<div class="container">
    <!-- 标题 -->
    <div class="header">
        <h1>File2Markdown</h1>
        <p>上传文件，一键转换为 Markdown 格式 —— 适用于 RAG 知识库构建</p>
        <div class="supported-types" id="supportedTypes"></div>
    </div>

    <!-- 上传区域 -->
    <div class="upload-area" id="uploadArea">
        <div class="upload-icon">📁</div>
        <h3>拖拽文件到此处，或点击选择文件</h3>
        <p>支持同时上传多个文件，单个文件最大 100MB</p>
        <button class="btn-upload" onclick="document.getElementById('fileInput').click()">选择文件</button>
        <input type="file" id="fileInput" multiple>
    </div>

    <!-- 文件列表 -->
    <div class="file-list-section" id="fileListSection" style="display:none;">
        <div class="actions-bar">
            <h2>文件列表 <span class="file-count" id="fileCount">0</span></h2>
            <div>
                <button class="btn-clear" onclick="clearAll()">清空列表</button>
                <button class="btn-convert-all" id="btnConvertAll" onclick="convertAll()">开始转换</button>
            </div>
        </div>
        <div class="progress-bar-container" id="progressContainer">
            <div class="progress-bar" id="progressBar"></div>
        </div>
        <table class="file-table">
            <thead>
                <tr>
                    <th style="width:5%">#</th>
                    <th style="width:30%">文件名</th>
                    <th style="width:10%">大小</th>
                    <th style="width:10%">类型</th>
                    <th style="width:15%">状态</th>
                    <th style="width:10%">耗时</th>
                    <th style="width:20%">操作</th>
                </tr>
            </thead>
            <tbody id="fileTableBody"></tbody>
        </table>
    </div>
</div>

<!-- 预览弹窗 -->
<div class="modal-overlay" id="previewModal">
    <div class="modal">
        <div class="modal-header">
            <h3 id="previewTitle">文件预览</h3>
            <button class="modal-close" onclick="closePreview()">✕</button>
        </div>
        <div class="modal-body">
            <!-- 左侧: 原文件预览 -->
            <div class="preview-pane">
                <div class="pane-header">
                    <span class="label label-original">原始文件</span>
                    <span id="previewOriginalName"></span>
                </div>
                <div class="pane-content" id="originalPreviewContent"></div>
            </div>
            <!-- 右侧: Markdown 预览 -->
            <div class="preview-pane">
                <div class="pane-header">
                    <span class="label label-markdown">Markdown</span>
                    <span id="previewMdInfo"></span>
                </div>
                <div class="pane-tabs">
                    <div class="pane-tab active" onclick="switchMdTab('rendered', this)">渲染预览</div>
                    <div class="pane-tab" onclick="switchMdTab('source', this)">Markdown 源码</div>
                </div>
                <div class="pane-content" id="mdPreviewContent"></div>
            </div>
        </div>
    </div>
</div>

<script>
    // ==================== 全局状态 ====================
    const fileList = []; // { id, file, status, result, error }
    let convertedCount = 0;

    // 文件类型颜色映射
    const typeColors = {
        doc: '#2b579a', docx: '#2b579a',
        xls: '#217346', xlsx: '#217346',
        ppt: '#d24726', pptx: '#d24726',
        pdf: '#e44d26', csv: '#217346',
        txt: '#666', json: '#f7df1e',
        jpg: '#ff6b6b', jpeg: '#ff6b6b', png: '#4ecdc4',
        eml: '#9b59b6', html: '#e44d26', htm: '#e44d26',
    };

    // ==================== 初始化 ====================
    document.addEventListener('DOMContentLoaded', () => {
        loadSupportedTypes();
        setupUploadArea();
        setupMarked();
    });

    function setupMarked() {
        marked.setOptions({
            highlight: function(code, lang) {
                if (lang && hljs.getLanguage(lang)) {
                    return hljs.highlight(code, { language: lang }).value;
                }
                return hljs.highlightAuto(code).value;
            },
            breaks: true,
            gfm: true
        });
    }

    async function loadSupportedTypes() {
        try {
            const resp = await fetch('/api/v1/convert/supported-types');
            const data = await resp.json();
            const container = document.getElementById('supportedTypes');
            if (data.types) {
                container.innerHTML = data.types.map(t => `<span class="type-tag">.${t}</span>`).join('');
            }
        } catch (e) {
            console.warn('加载支持类型失败', e);
        }
    }

    // ==================== 上传区域 ====================
    function setupUploadArea() {
        const area = document.getElementById('uploadArea');
        const input = document.getElementById('fileInput');

        // 拖拽
        area.addEventListener('dragover', (e) => {
            e.preventDefault();
            area.classList.add('dragover');
        });
        area.addEventListener('dragleave', () => {
            area.classList.remove('dragover');
        });
        area.addEventListener('drop', (e) => {
            e.preventDefault();
            area.classList.remove('dragover');
            handleFiles(e.dataTransfer.files);
        });

        // 点击
        area.addEventListener('click', (e) => {
            if (e.target.tagName !== 'BUTTON') {
                input.click();
            }
        });
        input.addEventListener('change', () => {
            handleFiles(input.files);
            input.value = '';
        });
    }

    function handleFiles(files) {
        if (!files || files.length === 0) return;
        for (const file of files) {
            const id = Date.now() + '_' + Math.random().toString(36).substr(2, 6);
            fileList.push({ id, file, status: 'waiting', result: null, error: null });
        }
        renderFileList();
    }

    // ==================== 文件列表渲染 ====================
    function renderFileList() {
        const section = document.getElementById('fileListSection');
        const tbody = document.getElementById('fileTableBody');
        const countEl = document.getElementById('fileCount');

        if (fileList.length === 0) {
            section.style.display = 'none';
            return;
        }
        section.style.display = 'block';
        countEl.textContent = fileList.length;

        tbody.innerHTML = fileList.map((item, idx) => {
            const ext = getExtension(item.file.name);
            const color = typeColors[ext] || '#999';
            const size = formatSize(item.file.size);

            let statusHtml = '';
            let actionsHtml = '';
            let timeHtml = '-';

            switch (item.status) {
                case 'waiting':
                    statusHtml = '<span class="status-tag status-waiting">⏳ 等待转换</span>';
                    break;
                case 'converting':
                    statusHtml = '<span class="status-tag status-converting"><span class="spinner"></span> 转换中</span>';
                    break;
                case 'success':
                    statusHtml = '<span class="status-tag status-success">✅ 转换成功</span>';
                    timeHtml = item.result?.convertTimeMs ? `${item.result.convertTimeMs}ms` : '-';
                    actionsHtml = `
                        <button class="btn-preview" onclick="openPreview('${item.id}')">预览</button>
                        <button class="btn-download" onclick="downloadMd('${item.id}')">下载 .md</button>
                    `;
                    break;
                case 'error':
                    statusHtml = `
                        <span class="status-tag status-error">❌ 转换失败</span>
                        <div class="error-msg">${item.error || '未知错误'}</div>
                    `;
                    break;
            }

            return `
                <tr>
                    <td>${idx + 1}</td>
                    <td>
                        <div class="file-name-cell">
                            <div class="file-icon" style="background:${color}">${ext.toUpperCase().substring(0, 4)}</div>
                            <span title="${item.file.name}">${truncate(item.file.name, 40)}</span>
                        </div>
                    </td>
                    <td class="file-size">${size}</td>
                    <td><span class="type-tag">.${ext}</span></td>
                    <td>${statusHtml}</td>
                    <td class="file-size">${timeHtml}</td>
                    <td>${actionsHtml}</td>
                </tr>
            `;
        }).join('');
    }

    // ==================== 转换逻辑 ====================
    async function convertAll() {
        const btn = document.getElementById('btnConvertAll');
        const progressContainer = document.getElementById('progressContainer');
        const progressBar = document.getElementById('progressBar');

        const pendingItems = fileList.filter(f => f.status === 'waiting' || f.status === 'error');
        if (pendingItems.length === 0) return;

        btn.disabled = true;
        btn.textContent = '转换中...';
        progressContainer.style.display = 'block';
        convertedCount = 0;

        const total = pendingItems.length;

        for (const item of pendingItems) {
            item.status = 'converting';
            item.error = null;
            renderFileList();

            try {
                const formData = new FormData();
                formData.append('file', item.file);

                const resp = await fetch('/api/v1/convert', {
                    method: 'POST',
                    body: formData
                });

                const data = await resp.json();

                if (resp.ok && data.success) {
                    item.status = 'success';
                    item.result = data;
                } else {
                    item.status = 'error';
                    item.error = data.message || `HTTP ${resp.status}`;
                }
            } catch (e) {
                item.status = 'error';
                item.error = e.message || '网络错误';
            }

            convertedCount++;
            progressBar.style.width = Math.round((convertedCount / total) * 100) + '%';
            renderFileList();
        }

        btn.disabled = false;
        btn.textContent = '开始转换';
        setTimeout(() => {
            progressContainer.style.display = 'none';
            progressBar.style.width = '0%';
        }, 1500);
    }

    // ==================== 预览 ====================
    function openPreview(id) {
        const item = fileList.find(f => f.id === id);
        if (!item || !item.result) return;

        const modal = document.getElementById('previewModal');
        document.getElementById('previewTitle').textContent = `预览: ${item.file.name}`;
        document.getElementById('previewOriginalName').textContent = item.file.name;
        document.getElementById('previewMdInfo').textContent =
            `${(item.result.markdown || '').length} 字符 | 转换耗时 ${item.result.convertTimeMs || 0}ms`;

        // 左侧: 原文件预览
        renderOriginalPreview(item);

        // 右侧: Markdown 预览 (默认渲染视图)
        renderMdPreview(item.result.markdown, 'rendered');

        // 重置 tab 状态
        document.querySelectorAll('.pane-tab').forEach((tab, i) => {
            tab.classList.toggle('active', i === 0);
        });

        // 保存当前预览的 markdown 到全局供 tab 切换使用
        window._currentPreviewMd = item.result.markdown;

        modal.classList.add('active');
        document.body.style.overflow = 'hidden';
    }

    function closePreview() {
        document.getElementById('previewModal').classList.remove('active');
        document.body.style.overflow = '';
        // 清理 blob URL
        const originalContent = document.getElementById('originalPreviewContent');
        const iframe = originalContent.querySelector('iframe');
        if (iframe && iframe.src.startsWith('blob:')) {
            URL.revokeObjectURL(iframe.src);
        }
        const img = originalContent.querySelector('img');
        if (img && img.src.startsWith('blob:')) {
            URL.revokeObjectURL(img.src);
        }
    }

    function renderOriginalPreview(item) {
        const container = document.getElementById('originalPreviewContent');
        const ext = getExtension(item.file.name);
        const fileUrl = URL.createObjectURL(item.file);

        if (ext === 'pdf') {
            container.innerHTML = `<div class="original-preview"><iframe src="${fileUrl}"></iframe></div>`;
        } else if (['jpg', 'jpeg', 'png', 'gif', 'bmp', 'webp'].includes(ext)) {
            container.innerHTML = `<div class="original-preview" style="display:flex;align-items:center;justify-content:center;height:100%;">
                <img src="${fileUrl}" alt="${item.file.name}">
            </div>`;
        } else if (['html', 'htm'].includes(ext)) {
            container.innerHTML = `<div class="original-preview"><iframe src="${fileUrl}" sandbox="allow-same-origin"></iframe></div>`;
        } else if (['txt', 'csv', 'json', 'md'].includes(ext)) {
            // 纯文本类可以读取内容展示
            const reader = new FileReader();
            reader.onload = (e) => {
                const text = e.target.result;
                container.innerHTML = `<pre style="white-space:pre-wrap;word-break:break-all;font-size:13px;line-height:1.6;font-family:Consolas,monospace;">${escapeHtml(text)}</pre>`;
            };
            reader.readAsText(item.file);
        } else if (ext === 'docx') {
            // ===== DOCX 预览: 使用 mammoth.js =====
            renderDocxPreview(item.file, container);
        } else if (['xlsx', 'xls'].includes(ext)) {
            // ===== Excel 预览: 使用 SheetJS =====
            renderExcelPreview(item.file, container);
        } else if (['pptx', 'ppt'].includes(ext)) {
            // ===== PPT 预览: 显示提取的文本内容 =====
            renderPptPreview(item, container, ext);
        } else if (ext === 'doc') {
            // ===== DOC 预览: 显示转换后的文本摘要 =====
            renderDocPreview(item, container);
        } else {
            // 其他未知类型
            const color = typeColors[ext] || '#999';
            container.innerHTML = `
                <div class="no-preview">
                    <div class="file-icon" style="background:${color};width:64px;height:64px;font-size:20px;border-radius:12px;">${ext.toUpperCase()}</div>
                    <p style="margin-top:16px;font-size:15px;font-weight:600;">${item.file.name}</p>
                    <p style="margin-top:8px;">此文件类型不支持浏览器内直接预览</p>
                    <p style="margin-top:4px;font-size:12px;color:#bbb;">文件大小: ${formatSize(item.file.size)}</p>
                </div>
            `;
        }
    }

    // ===== DOCX 预览 (mammoth.js) =====
    async function renderDocxPreview(file, container) {
        container.innerHTML = `<div class="office-preview-loading"><span class="spinner-lg"></span> 正在解析 DOCX 文件...</div>`;

        try {
            const arrayBuffer = await file.arrayBuffer();
            const result = await mammoth.convertToHtml({ arrayBuffer: arrayBuffer }, {
                styleMap: [
                    "p[style-name='Heading 1'] => h1:fresh",
                    "p[style-name='Heading 2'] => h2:fresh",
                    "p[style-name='Heading 3'] => h3:fresh",
                    "p[style-name='Heading 4'] => h4:fresh",
                ]
            });
            container.innerHTML = `<div class="office-preview-container">${result.value}</div>`;

            // 如果有警告信息
            if (result.messages && result.messages.length > 0) {
                console.log('Mammoth warnings:', result.messages);
            }
        } catch (e) {
            console.error('DOCX preview failed:', e);
            container.innerHTML = `
                <div class="no-preview">
                    <div class="icon">📄</div>
                    <p style="margin-top:8px;font-weight:600;">DOCX 预览加载失败</p>
                    <p style="margin-top:4px;font-size:12px;color:#bbb;">${e.message || '未知错误'}</p>
                    <p style="margin-top:8px;font-size:13px;">请查看右侧的 Markdown 转换结果</p>
                </div>
            `;
        }
    }

    // ===== Excel 预览 (SheetJS) =====
    async function renderExcelPreview(file, container) {
        container.innerHTML = `<div class="office-preview-loading"><span class="spinner-lg"></span> 正在解析 Excel 文件...</div>`;

        try {
            const arrayBuffer = await file.arrayBuffer();
            const workbook = XLSX.read(arrayBuffer, { type: 'array' });
            const sheetNames = workbook.SheetNames;

            if (sheetNames.length === 0) {
                container.innerHTML = `<div class="no-preview"><p>Excel 文件为空</p></div>`;
                return;
            }

            // 构建 Sheet 标签页 + 表格内容
            let html = '<div class="office-preview-container">';

            // Sheet 标签
            if (sheetNames.length > 1) {
                html += '<div class="sheet-tabs">';
                sheetNames.forEach((name, idx) => {
                    html += `<div class="sheet-tab ${idx === 0 ? 'active' : ''}" 
                                 onclick="switchSheetTab(${idx}, this)">${escapeHtml(name)}</div>`;
                });
                html += '</div>';
            }

            // 每个 Sheet 的表格
            sheetNames.forEach((name, idx) => {
                const sheet = workbook.Sheets[name];
                const tableHtml = XLSX.utils.sheet_to_html(sheet, { id: `sheet-table-${idx}` });
                html += `<div class="sheet-content" id="sheet-content-${idx}" style="${idx > 0 ? 'display:none;' : ''}">`;
                html += tableHtml;
                html += '</div>';
            });

            html += '</div>';
            container.innerHTML = html;

        } catch (e) {
            console.error('Excel preview failed:', e);
            container.innerHTML = `
                <div class="no-preview">
                    <div class="icon">📊</div>
                    <p style="margin-top:8px;font-weight:600;">Excel 预览加载失败</p>
                    <p style="margin-top:4px;font-size:12px;color:#bbb;">${e.message || '未知错误'}</p>
                    <p style="margin-top:8px;font-size:13px;">请查看右侧的 Markdown 转换结果</p>
                </div>
            `;
        }
    }

    // Sheet 标签切换
    function switchSheetTab(idx, tabEl) {
        // 切换标签样式
        document.querySelectorAll('.sheet-tab').forEach(t => t.classList.remove('active'));
        tabEl.classList.add('active');
        // 切换内容
        document.querySelectorAll('.sheet-content').forEach((el, i) => {
            el.style.display = i === idx ? '' : 'none';
        });
    }

    // ===== PPT 预览 =====
    function renderPptPreview(item, container, ext) {
        // PPT/PPTX 无法在浏览器中直接渲染, 但我们可以展示文本摘要
        const markdown = item.result ? item.result.markdown : '';
        if (markdown) {
            container.innerHTML = `
                <div class="office-preview-container">
                    <div style="text-align:center;padding:12px;background:#fff7e6;border-radius:8px;margin-bottom:16px;">
                        <span style="color:#fa8c16;font-weight:600;">📊 PPT 内容预览</span>
                        <span style="color:#999;font-size:12px;margin-left:8px;">基于转换结果渲染</span>
                    </div>
                    <div class="markdown-body">${marked.parse(markdown)}</div>
                </div>
            `;
            // 高亮代码
            container.querySelectorAll('pre code').forEach(block => hljs.highlightElement(block));
        } else {
            const color = typeColors[ext] || '#d24726';
            container.innerHTML = `
                <div class="no-preview">
                    <div class="file-icon" style="background:${color};width:64px;height:64px;font-size:20px;border-radius:12px;">${ext.toUpperCase()}</div>
                    <p style="margin-top:16px;font-size:15px;font-weight:600;">${item.file.name}</p>
                    <p style="margin-top:8px;">PPT 文件暂不支持实时预览</p>
                    <p style="margin-top:4px;font-size:12px;color:#bbb;">请查看右侧的 Markdown 转换结果</p>
                </div>
            `;
        }
    }

    // ===== DOC 预览 =====
    function renderDocPreview(item, container) {
        const markdown = item.result ? item.result.markdown : '';
        if (markdown) {
            container.innerHTML = `
                <div class="office-preview-container">
                    <div style="text-align:center;padding:12px;background:#e6f7ff;border-radius:8px;margin-bottom:16px;">
                        <span style="color:#1890ff;font-weight:600;">📝 DOC 内容预览</span>
                        <span style="color:#999;font-size:12px;margin-left:8px;">基于转换结果渲染</span>
                    </div>
                    <div class="markdown-body">${marked.parse(markdown)}</div>
                </div>
            `;
            container.querySelectorAll('pre code').forEach(block => hljs.highlightElement(block));
            // 渲染数学公式
            renderKatexMath(container);
        } else {
            container.innerHTML = `
                <div class="no-preview">
                    <div class="file-icon" style="background:#2b579a;width:64px;height:64px;font-size:20px;border-radius:12px;">DOC</div>
                    <p style="margin-top:16px;font-size:15px;font-weight:600;">${item.file.name}</p>
                    <p style="margin-top:8px;">DOC 格式暂不支持浏览器实时预览</p>
                    <p style="margin-top:4px;font-size:12px;color:#bbb;">请查看右侧的 Markdown 转换结果</p>
                </div>
            `;
        }
    }

    function renderMdPreview(markdown, mode) {
        const container = document.getElementById('mdPreviewContent');
        if (mode === 'rendered') {
            container.innerHTML = `<div class="markdown-body">${marked.parse(markdown || '')}</div>`;
            // 高亮代码块
            container.querySelectorAll('pre code').forEach(block => hljs.highlightElement(block));
            // 渲染 LaTeX 数学公式
            renderMathInElement(container);
        } else {
            container.innerHTML = `<div class="md-source">${escapeHtml(markdown || '')}</div>`;
        }
    }

    /**
     * 使用 KaTeX 渲染元素内的数学公式
     */
    function renderKatexMath(element) {
        if (typeof window.renderMathInElement === 'function' && typeof katex !== 'undefined') {
            try {
                window.renderMathInElement(element, {
                    delimiters: [
                        {left: '$$', right: '$$', display: true},
                        {left: '$', right: '$', display: false},
                        {left: '\\(', right: '\\)', display: false},
                        {left: '\\[', right: '\\]', display: true}
                    ],
                    throwOnError: false,
                    errorColor: '#cc0000'
                });
            } catch (e) {
                console.warn('KaTeX 渲染失败:', e);
            }
        }
    }

    function switchMdTab(mode, tabEl) {
        document.querySelectorAll('.pane-tab').forEach(t => t.classList.remove('active'));
        tabEl.classList.add('active');
        renderMdPreview(window._currentPreviewMd, mode);
    }

    // ==================== 下载 Markdown ====================
    function downloadMd(id) {
        const item = fileList.find(f => f.id === id);
        if (!item || !item.result) return;

        const mdContent = item.result.markdown || '';
        const blob = new Blob([mdContent], { type: 'text/markdown;charset=utf-8' });
        const url = URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = item.file.name.replace(/\.[^.]+$/, '') + '.md';
        document.body.appendChild(a);
        a.click();
        document.body.removeChild(a);
        URL.revokeObjectURL(url);
    }

    // ==================== 工具函数 ====================
    function clearAll() {
        fileList.length = 0;
        renderFileList();
    }

    function getExtension(name) {
        return (name || '').split('.').pop().toLowerCase();
    }

    function formatSize(bytes) {
        if (bytes < 1024) return bytes + ' B';
        if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB';
        return (bytes / (1024 * 1024)).toFixed(1) + ' MB';
    }

    function truncate(str, len) {
        return str.length > len ? str.substring(0, len - 3) + '...' : str;
    }

    function escapeHtml(str) {
        const div = document.createElement('div');
        div.textContent = str;
        return div.innerHTML;
    }

    // ESC 关闭弹窗
    document.addEventListener('keydown', (e) => {
        if (e.key === 'Escape') closePreview();
    });
    // 点击遮罩关闭
    document.getElementById('previewModal').addEventListener('click', (e) => {
        if (e.target === e.currentTarget) closePreview();
    });
</script>

</body>
</html>

```

```html
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>File2Markdown - 文件转 Markdown 服务</title>
    <link rel="icon" type="image/svg+xml" href="/favicon.svg">
    <!-- Marked.js: Markdown 渲染 -->
    <script src="https://cdn.jsdelivr.net/npm/marked/marked.min.js"></script>
    <!-- highlight.js: 代码高亮 -->
    <link rel="stylesheet" href="https://cdn.jsdelivr.net/gh/highlightjs/cdn-release@11.9.0/build/styles/github.min.css">
    <script src="https://cdn.jsdelivr.net/gh/highlightjs/cdn-release@11.9.0/build/highlight.min.js"></script>
    <!-- KaTeX: LaTeX 数学公式渲染 -->
    <link rel="stylesheet" href="https://cdn.jsdelivr.net/npm/katex@0.16.9/dist/katex.min.css">
    <script src="https://cdn.jsdelivr.net/npm/katex@0.16.9/dist/katex.min.js"></script>
    <script src="https://cdn.jsdelivr.net/npm/katex@0.16.9/dist/contrib/auto-render.min.js"></script>
    <!-- Mammoth.js: DOCX 预览 -->
    <script src="https://cdn.jsdelivr.net/npm/mammoth@1.6.0/mammoth.browser.min.js"></script>
    <!-- SheetJS: XLSX/XLS 预览 -->
    <script src="https://cdn.jsdelivr.net/npm/xlsx@0.18.5/dist/xlsx.full.min.js"></script>
    <style>
        /* ==================== 全局样式 ==================== */
        * { margin: 0; padding: 0; box-sizing: border-box; }
        body {
            font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, "Helvetica Neue", Arial, "Noto Sans SC", sans-serif;
            background: #f0f2f5;
            color: #333;
            min-height: 100vh;
        }
        .container {
            max-width: 1200px;
            margin: 0 auto;
            padding: 24px;
        }

        /* ==================== 顶部标题 ==================== */
        .header {
            text-align: center;
            padding: 32px 0 16px;
        }
        .header h1 {
            font-size: 28px;
            color: #1a1a2e;
            font-weight: 700;
        }
        .header p {
            color: #666;
            margin-top: 8px;
            font-size: 14px;
        }
        .supported-types {
            display: flex;
            flex-wrap: wrap;
            justify-content: center;
            gap: 6px;
            margin-top: 12px;
        }
        .type-tag {
            display: inline-block;
            padding: 2px 10px;
            background: #e8f4fd;
            color: #1890ff;
            border-radius: 12px;
            font-size: 12px;
            font-weight: 500;
        }

        /* ==================== 上传区域 ==================== */
        .upload-area {
            margin: 24px 0;
            border: 2px dashed #d0d5dd;
            border-radius: 12px;
            padding: 48px 24px;
            text-align: center;
            background: #fff;
            cursor: pointer;
            transition: all 0.3s;
            position: relative;
        }
        .upload-area:hover, .upload-area.dragover {
            border-color: #1890ff;
            background: #f0f7ff;
        }
        .upload-area.dragover {
            transform: scale(1.01);
        }
        .upload-icon {
            font-size: 48px;
            margin-bottom: 12px;
        }
        .upload-area h3 {
            font-size: 16px;
            color: #333;
            margin-bottom: 6px;
        }
        .upload-area p {
            color: #999;
            font-size: 13px;
        }
        .upload-area input[type="file"] {
            display: none;
        }
        .btn-upload {
            display: inline-block;
            margin-top: 16px;
            padding: 8px 24px;
            background: #1890ff;
            color: #fff;
            border: none;
            border-radius: 6px;
            font-size: 14px;
            cursor: pointer;
            transition: background 0.2s;
        }
        .btn-upload:hover { background: #096dd9; }

        /* ==================== 文件列表 ==================== */
        .file-list-section {
            background: #fff;
            border-radius: 12px;
            padding: 20px;
            margin-bottom: 24px;
            box-shadow: 0 1px 3px rgba(0,0,0,0.06);
        }
        .file-list-section h2 {
            font-size: 16px;
            margin-bottom: 16px;
            display: flex;
            align-items: center;
            gap: 8px;
        }
        .file-count {
            background: #1890ff;
            color: #fff;
            border-radius: 10px;
            padding: 1px 8px;
            font-size: 12px;
            font-weight: 500;
        }
        .file-table {
            width: 100%;
            border-collapse: collapse;
        }
        .file-table th {
            text-align: left;
            padding: 10px 12px;
            background: #fafafa;
            border-bottom: 1px solid #eee;
            font-weight: 600;
            font-size: 13px;
            color: #666;
        }
        .file-table td {
            padding: 12px;
            border-bottom: 1px solid #f0f0f0;
            font-size: 13px;
            vertical-align: middle;
        }
        .file-table tr:hover td { background: #fafbfc; }
        .file-name-cell {
            display: flex;
            align-items: center;
            gap: 8px;
        }
        .file-icon {
            width: 32px;
            height: 32px;
            border-radius: 6px;
            display: flex;
            align-items: center;
            justify-content: center;
            font-size: 12px;
            font-weight: 700;
            color: #fff;
            flex-shrink: 0;
        }
        .file-size { color: #999; }

        /* 状态标签 */
        .status-tag {
            display: inline-flex;
            align-items: center;
            gap: 4px;
            padding: 3px 10px;
            border-radius: 12px;
            font-size: 12px;
            font-weight: 500;
        }
        .status-waiting { background: #f0f0f0; color: #999; }
        .status-converting { background: #fff7e6; color: #fa8c16; }
        .status-success { background: #f6ffed; color: #52c41a; }
        .status-error { background: #fff1f0; color: #ff4d4f; }

        .error-msg {
            font-size: 12px;
            color: #ff4d4f;
            margin-top: 4px;
            max-width: 260px;
            word-break: break-all;
        }

        /* 按钮 */
        .btn-preview {
            padding: 4px 12px;
            background: #1890ff;
            color: #fff;
            border: none;
            border-radius: 4px;
            cursor: pointer;
            font-size: 12px;
            transition: background 0.2s;
        }
        .btn-preview:hover { background: #096dd9; }
        .btn-preview:disabled {
            background: #d9d9d9;
            cursor: not-allowed;
        }
        .btn-download {
            padding: 4px 12px;
            background: #52c41a;
            color: #fff;
            border: none;
            border-radius: 4px;
            cursor: pointer;
            font-size: 12px;
            margin-left: 6px;
            transition: background 0.2s;
        }
        .btn-download:hover { background: #389e0d; }

        /* 转换全部按钮 */
        .actions-bar {
            display: flex;
            justify-content: space-between;
            align-items: center;
            margin-bottom: 16px;
        }
        .btn-convert-all {
            padding: 8px 20px;
            background: #722ed1;
            color: #fff;
            border: none;
            border-radius: 6px;
            cursor: pointer;
            font-size: 14px;
            font-weight: 500;
            transition: background 0.2s;
        }
        .btn-convert-all:hover { background: #531dab; }
        .btn-convert-all:disabled { background: #d9d9d9; cursor: not-allowed; }
        .btn-clear {
            padding: 8px 16px;
            background: #fff;
            color: #666;
            border: 1px solid #d9d9d9;
            border-radius: 6px;
            cursor: pointer;
            font-size: 13px;
            transition: all 0.2s;
        }
        .btn-clear:hover { border-color: #ff4d4f; color: #ff4d4f; }

        /* 进度条 */
        .progress-bar-container {
            width: 100%;
            height: 4px;
            background: #f0f0f0;
            border-radius: 2px;
            margin-top: 8px;
            overflow: hidden;
            display: none;
        }
        .progress-bar {
            height: 100%;
            background: linear-gradient(90deg, #1890ff, #722ed1);
            border-radius: 2px;
            transition: width 0.3s;
            width: 0%;
        }

        /* ==================== 预览弹窗 ==================== */
        .modal-overlay {
            display: none;
            position: fixed;
            top: 0; left: 0;
            width: 100%; height: 100%;
            background: rgba(0,0,0,0.5);
            z-index: 1000;
            justify-content: center;
            align-items: center;
        }
        .modal-overlay.active { display: flex; }
        .modal {
            width: 95vw;
            height: 90vh;
            background: #fff;
            border-radius: 12px;
            display: flex;
            flex-direction: column;
            overflow: hidden;
            box-shadow: 0 8px 40px rgba(0,0,0,0.2);
        }
        .modal-header {
            padding: 16px 24px;
            border-bottom: 1px solid #eee;
            display: flex;
            justify-content: space-between;
            align-items: center;
            flex-shrink: 0;
        }
        .modal-header h3 {
            font-size: 16px;
            font-weight: 600;
        }
        .modal-close {
            width: 32px; height: 32px;
            border: none;
            background: #f5f5f5;
            border-radius: 50%;
            font-size: 18px;
            cursor: pointer;
            display: flex;
            align-items: center;
            justify-content: center;
            transition: background 0.2s;
        }
        .modal-close:hover { background: #ff4d4f; color: #fff; }

        .modal-body {
            flex: 1;
            display: flex;
            overflow: hidden;
        }
        .preview-pane {
            flex: 1;
            display: flex;
            flex-direction: column;
            overflow: hidden;
        }
        .preview-pane:first-child {
            border-right: 1px solid #eee;
        }
        .pane-header {
            padding: 10px 16px;
            background: #fafafa;
            border-bottom: 1px solid #eee;
            font-size: 13px;
            font-weight: 600;
            color: #666;
            flex-shrink: 0;
            display: flex;
            align-items: center;
            gap: 8px;
        }
        .pane-header .label {
            padding: 2px 8px;
            border-radius: 4px;
            font-size: 11px;
            font-weight: 600;
        }
        .label-original { background: #e6f7ff; color: #1890ff; }
        .label-markdown { background: #f6ffed; color: #52c41a; }
        .pane-content {
            flex: 1;
            overflow: auto;
            padding: 16px;
        }

        /* 原文件预览 */
        .original-preview {
            width: 100%;
            height: 100%;
        }
        .original-preview iframe {
            width: 100%;
            height: 100%;
            border: none;
        }
        .original-preview img {
            max-width: 100%;
            max-height: 100%;
            object-fit: contain;
        }
        .no-preview {
            display: flex;
            flex-direction: column;
            align-items: center;
            justify-content: center;
            height: 100%;
            color: #999;
        }
        .no-preview .icon { font-size: 48px; margin-bottom: 12px; }
        .no-preview p { font-size: 14px; }

        /* Office 预览容器 */
        .office-preview-container {
            width: 100%;
            height: 100%;
            overflow: auto;
            padding: 20px;
            background: #fff;
        }
        .office-preview-container table {
            border-collapse: collapse;
            width: 100%;
            font-size: 13px;
        }
        .office-preview-container th,
        .office-preview-container td {
            border: 1px solid #ddd;
            padding: 8px 12px;
            text-align: left;
        }
        .office-preview-container th {
            background: #f5f5f5;
            font-weight: 600;
        }
        .office-preview-container tr:nth-child(even) {
            background: #fafafa;
        }
        .office-preview-loading {
            display: flex;
            align-items: center;
            justify-content: center;
            height: 100%;
            color: #999;
            font-size: 14px;
        }
        .office-preview-loading .spinner-lg {
            display: inline-block;
            width: 24px;
            height: 24px;
            border: 3px solid #1890ff;
            border-top-color: transparent;
            border-radius: 50%;
            animation: spin 0.8s linear infinite;
            margin-right: 8px;
        }
        .sheet-tabs {
            display: flex;
            gap: 0;
            border-bottom: 2px solid #eee;
            margin-bottom: 12px;
            flex-wrap: wrap;
        }
        .sheet-tab {
            padding: 6px 16px;
            cursor: pointer;
            font-size: 12px;
            color: #666;
            border-bottom: 2px solid transparent;
            margin-bottom: -2px;
            transition: all 0.2s;
        }
        .sheet-tab:hover { color: #1890ff; }
        .sheet-tab.active {
            color: #1890ff;
            border-bottom-color: #1890ff;
            font-weight: 600;
        }

        /* Markdown 预览 */
        .markdown-body {
            line-height: 1.7;
            font-size: 14px;
        }
        .markdown-body h1 { font-size: 24px; margin: 16px 0 8px; padding-bottom: 8px; border-bottom: 1px solid #eee; }
        .markdown-body h2 { font-size: 20px; margin: 14px 0 6px; padding-bottom: 6px; border-bottom: 1px solid #f0f0f0; }
        .markdown-body h3 { font-size: 16px; margin: 12px 0 4px; }
        .markdown-body p { margin: 8px 0; }
        .markdown-body ul, .markdown-body ol { padding-left: 24px; margin: 8px 0; }
        .markdown-body li { margin: 4px 0; }
        .markdown-body table { border-collapse: collapse; margin: 12px 0; width: 100%; }
        .markdown-body th, .markdown-body td {
            border: 1px solid #ddd;
            padding: 8px 12px;
            text-align: left;
            font-size: 13px;
        }
        .markdown-body th { background: #fafafa; font-weight: 600; }
        .markdown-body tr:nth-child(even) { background: #fafafa; }
        .markdown-body code {
            background: #f5f5f5;
            padding: 2px 6px;
            border-radius: 3px;
            font-size: 13px;
            font-family: "SFMono-Regular", Consolas, "Liberation Mono", Menlo, monospace;
        }
        .markdown-body pre {
            background: #f6f8fa;
            padding: 12px 16px;
            border-radius: 6px;
            overflow-x: auto;
            margin: 12px 0;
        }
        .markdown-body pre code { background: none; padding: 0; }
        .markdown-body blockquote {
            border-left: 4px solid #ddd;
            padding-left: 16px;
            color: #666;
            margin: 8px 0;
        }
        .markdown-body hr { border: none; border-top: 1px solid #eee; margin: 16px 0; }
        .markdown-body img { max-width: 100%; }

        /* Markdown 源码 Tab */
        .pane-tabs {
            display: flex;
            gap: 0;
            flex-shrink: 0;
            background: #fafafa;
            border-bottom: 1px solid #eee;
        }
        .pane-tab {
            padding: 8px 20px;
            font-size: 13px;
            cursor: pointer;
            border-bottom: 2px solid transparent;
            color: #666;
            transition: all 0.2s;
        }
        .pane-tab:hover { color: #1890ff; }
        .pane-tab.active {
            color: #1890ff;
            border-bottom-color: #1890ff;
            font-weight: 600;
        }
        .md-source {
            font-family: "SFMono-Regular", Consolas, monospace;
            font-size: 13px;
            line-height: 1.6;
            white-space: pre-wrap;
            word-break: break-all;
            color: #333;
        }

        /* ==================== 空状态 ==================== */
        .empty-state {
            text-align: center;
            padding: 40px;
            color: #999;
        }
        .empty-state .icon { font-size: 40px; margin-bottom: 8px; }

        /* ==================== 加载动画 ==================== */
        .spinner {
            display: inline-block;
            width: 14px; height: 14px;
            border: 2px solid #fa8c16;
            border-top-color: transparent;
            border-radius: 50%;
            animation: spin 0.8s linear infinite;
        }
        @keyframes spin { to { transform: rotate(360deg); } }

        /* ==================== 响应式 ==================== */
        @media (max-width: 768px) {
            .modal { width: 100vw; height: 100vh; border-radius: 0; }
            .modal-body { flex-direction: column; }
            .preview-pane:first-child { border-right: none; border-bottom: 1px solid #eee; }
        }
    </style>
</head>
<body>

<div class="container">
    <!-- 标题 -->
    <div class="header">
        <h1>File2Markdown</h1>
        <p>上传文件，一键转换为 Markdown 格式 —— 适用于 RAG 知识库构建</p>
        <div class="supported-types" id="supportedTypes"></div>
    </div>

    <!-- 上传区域 -->
    <div class="upload-area" id="uploadArea">
        <div class="upload-icon">📁</div>
        <h3>拖拽文件到此处，或点击选择文件</h3>
        <p>支持同时上传多个文件，单个文件最大 100MB</p>
        <button class="btn-upload" onclick="document.getElementById('fileInput').click()">选择文件</button>
        <input type="file" id="fileInput" multiple>
    </div>

    <!-- 文件列表 -->
    <div class="file-list-section" id="fileListSection" style="display:none;">
        <div class="actions-bar">
            <h2>文件列表 <span class="file-count" id="fileCount">0</span></h2>
            <div>
                <button class="btn-clear" onclick="clearAll()">清空列表</button>
                <button class="btn-convert-all" id="btnConvertAll" onclick="convertAll()">开始转换</button>
            </div>
        </div>
        <div class="progress-bar-container" id="progressContainer">
            <div class="progress-bar" id="progressBar"></div>
        </div>
        <table class="file-table">
            <thead>
                <tr>
                    <th style="width:5%">#</th>
                    <th style="width:30%">文件名</th>
                    <th style="width:10%">大小</th>
                    <th style="width:10%">类型</th>
                    <th style="width:15%">状态</th>
                    <th style="width:10%">耗时</th>
                    <th style="width:20%">操作</th>
                </tr>
            </thead>
            <tbody id="fileTableBody"></tbody>
        </table>
    </div>
</div>

<!-- 预览弹窗 -->
<div class="modal-overlay" id="previewModal">
    <div class="modal">
        <div class="modal-header">
            <h3 id="previewTitle">文件预览</h3>
            <button class="modal-close" onclick="closePreview()">✕</button>
        </div>
        <div class="modal-body">
            <!-- 左侧: 原文件预览 -->
            <div class="preview-pane">
                <div class="pane-header">
                    <span class="label label-original">原始文件</span>
                    <span id="previewOriginalName"></span>
                </div>
                <div class="pane-content" id="originalPreviewContent"></div>
            </div>
            <!-- 右侧: Markdown 预览 -->
            <div class="preview-pane">
                <div class="pane-header">
                    <span class="label label-markdown">Markdown</span>
                    <span id="previewMdInfo"></span>
                </div>
                <div class="pane-tabs">
                    <div class="pane-tab active" onclick="switchMdTab('rendered', this)">渲染预览</div>
                    <div class="pane-tab" onclick="switchMdTab('source', this)">Markdown 源码</div>
                </div>
                <div class="pane-content" id="mdPreviewContent"></div>
            </div>
        </div>
    </div>
</div>

<script>
    // ==================== 全局状态 ====================
    const fileList = []; // { id, file, status, result, error }
    let convertedCount = 0;

    // 文件类型颜色映射
    const typeColors = {
        doc: '#2b579a', docx: '#2b579a',
        xls: '#217346', xlsx: '#217346',
        ppt: '#d24726', pptx: '#d24726',
        pdf: '#e44d26', csv: '#217346',
        txt: '#666', json: '#f7df1e',
        jpg: '#ff6b6b', jpeg: '#ff6b6b', png: '#4ecdc4',
        eml: '#9b59b6', html: '#e44d26', htm: '#e44d26',
    };

    // ==================== 初始化 ====================
    document.addEventListener('DOMContentLoaded', () => {
        loadSupportedTypes();
        setupUploadArea();
        setupMarked();
    });

    function setupMarked() {
        marked.setOptions({
            highlight: function(code, lang) {
                if (lang && hljs.getLanguage(lang)) {
                    return hljs.highlight(code, { language: lang }).value;
                }
                return hljs.highlightAuto(code).value;
            },
            breaks: true,
            gfm: true
        });
    }

    async function loadSupportedTypes() {
        try {
            const resp = await fetch('/api/v1/convert/supported-types');
            const data = await resp.json();
            const container = document.getElementById('supportedTypes');
            if (data.types) {
                container.innerHTML = data.types.map(t => `<span class="type-tag">.${t}</span>`).join('');
            }
        } catch (e) {
            console.warn('加载支持类型失败', e);
        }
    }

    // ==================== 上传区域 ====================
    function setupUploadArea() {
        const area = document.getElementById('uploadArea');
        const input = document.getElementById('fileInput');

        // 拖拽
        area.addEventListener('dragover', (e) => {
            e.preventDefault();
            area.classList.add('dragover');
        });
        area.addEventListener('dragleave', () => {
            area.classList.remove('dragover');
        });
        area.addEventListener('drop', (e) => {
            e.preventDefault();
            area.classList.remove('dragover');
            handleFiles(e.dataTransfer.files);
        });

        // 点击
        area.addEventListener('click', (e) => {
            if (e.target.tagName !== 'BUTTON') {
                input.click();
            }
        });
        input.addEventListener('change', () => {
            handleFiles(input.files);
            input.value = '';
        });
    }

    function handleFiles(files) {
        if (!files || files.length === 0) return;
        for (const file of files) {
            const id = Date.now() + '_' + Math.random().toString(36).substr(2, 6);
            fileList.push({ id, file, status: 'waiting', result: null, error: null });
        }
        renderFileList();
    }

    // ==================== 文件列表渲染 ====================
    function renderFileList() {
        const section = document.getElementById('fileListSection');
        const tbody = document.getElementById('fileTableBody');
        const countEl = document.getElementById('fileCount');

        if (fileList.length === 0) {
            section.style.display = 'none';
            return;
        }
        section.style.display = 'block';
        countEl.textContent = fileList.length;

        tbody.innerHTML = fileList.map((item, idx) => {
            const ext = getExtension(item.file.name);
            const color = typeColors[ext] || '#999';
            const size = formatSize(item.file.size);

            let statusHtml = '';
            let actionsHtml = '';
            let timeHtml = '-';

            switch (item.status) {
                case 'waiting':
                    statusHtml = '<span class="status-tag status-waiting">⏳ 等待转换</span>';
                    break;
                case 'converting':
                    statusHtml = '<span class="status-tag status-converting"><span class="spinner"></span> 转换中</span>';
                    break;
                case 'success':
                    statusHtml = '<span class="status-tag status-success">✅ 转换成功</span>';
                    timeHtml = item.result?.convertTimeMs ? `${item.result.convertTimeMs}ms` : '-';
                    actionsHtml = `
                        <button class="btn-preview" onclick="openPreview('${item.id}')">预览</button>
                        <button class="btn-download" onclick="downloadMd('${item.id}')">下载 .md</button>
                    `;
                    break;
                case 'error':
                    statusHtml = `
                        <span class="status-tag status-error">❌ 转换失败</span>
                        <div class="error-msg">${item.error || '未知错误'}</div>
                    `;
                    break;
            }

            return `
                <tr>
                    <td>${idx + 1}</td>
                    <td>
                        <div class="file-name-cell">
                            <div class="file-icon" style="background:${color}">${ext.toUpperCase().substring(0, 4)}</div>
                            <span title="${item.file.name}">${truncate(item.file.name, 40)}</span>
                        </div>
                    </td>
                    <td class="file-size">${size}</td>
                    <td><span class="type-tag">.${ext}</span></td>
                    <td>${statusHtml}</td>
                    <td class="file-size">${timeHtml}</td>
                    <td>${actionsHtml}</td>
                </tr>
            `;
        }).join('');
    }

    // ==================== 转换逻辑 ====================
    async function convertAll() {
        const btn = document.getElementById('btnConvertAll');
        const progressContainer = document.getElementById('progressContainer');
        const progressBar = document.getElementById('progressBar');

        const pendingItems = fileList.filter(f => f.status === 'waiting' || f.status === 'error');
        if (pendingItems.length === 0) return;

        btn.disabled = true;
        btn.textContent = '转换中...';
        progressContainer.style.display = 'block';
        convertedCount = 0;

        const total = pendingItems.length;

        for (const item of pendingItems) {
            item.status = 'converting';
            item.error = null;
            renderFileList();

            try {
                const formData = new FormData();
                formData.append('file', item.file);

                const resp = await fetch('/api/v1/convert', {
                    method: 'POST',
                    body: formData
                });

                const data = await resp.json();

                if (resp.ok && data.success) {
                    item.status = 'success';
                    item.result = data;
                } else {
                    item.status = 'error';
                    item.error = data.message || `HTTP ${resp.status}`;
                }
            } catch (e) {
                item.status = 'error';
                item.error = e.message || '网络错误';
            }

            convertedCount++;
            progressBar.style.width = Math.round((convertedCount / total) * 100) + '%';
            renderFileList();
        }

        btn.disabled = false;
        btn.textContent = '开始转换';
        setTimeout(() => {
            progressContainer.style.display = 'none';
            progressBar.style.width = '0%';
        }, 1500);
    }

    // ==================== 预览 ====================
    function openPreview(id) {
        const item = fileList.find(f => f.id === id);
        if (!item || !item.result) return;

        const modal = document.getElementById('previewModal');
        document.getElementById('previewTitle').textContent = `预览: ${item.file.name}`;
        document.getElementById('previewOriginalName').textContent = item.file.name;
        document.getElementById('previewMdInfo').textContent =
            `${(item.result.markdown || '').length} 字符 | 转换耗时 ${item.result.convertTimeMs || 0}ms`;

        // 左侧: 原文件预览
        renderOriginalPreview(item);

        // 右侧: Markdown 预览 (默认渲染视图)
        renderMdPreview(item.result.markdown, 'rendered');

        // 重置 tab 状态
        document.querySelectorAll('.pane-tab').forEach((tab, i) => {
            tab.classList.toggle('active', i === 0);
        });

        // 保存当前预览的 markdown 到全局供 tab 切换使用
        window._currentPreviewMd = item.result.markdown;

        modal.classList.add('active');
        document.body.style.overflow = 'hidden';
    }

    function closePreview() {
        document.getElementById('previewModal').classList.remove('active');
        document.body.style.overflow = '';
        // 清理 blob URL
        const originalContent = document.getElementById('originalPreviewContent');
        const iframe = originalContent.querySelector('iframe');
        if (iframe && iframe.src.startsWith('blob:')) {
            URL.revokeObjectURL(iframe.src);
        }
        const img = originalContent.querySelector('img');
        if (img && img.src.startsWith('blob:')) {
            URL.revokeObjectURL(img.src);
        }
    }

    function renderOriginalPreview(item) {
        const container = document.getElementById('originalPreviewContent');
        const ext = getExtension(item.file.name);
        const fileUrl = URL.createObjectURL(item.file);

        if (ext === 'pdf') {
            container.innerHTML = `<div class="original-preview"><iframe src="${fileUrl}"></iframe></div>`;
        } else if (['jpg', 'jpeg', 'png', 'gif', 'bmp', 'webp'].includes(ext)) {
            container.innerHTML = `<div class="original-preview" style="display:flex;align-items:center;justify-content:center;height:100%;">
                <img src="${fileUrl}" alt="${item.file.name}">
            </div>`;
        } else if (['html', 'htm'].includes(ext)) {
            container.innerHTML = `<div class="original-preview"><iframe src="${fileUrl}" sandbox="allow-same-origin"></iframe></div>`;
        } else if (['txt', 'csv', 'json', 'md'].includes(ext)) {
            // 纯文本类可以读取内容展示
            const reader = new FileReader();
            reader.onload = (e) => {
                const text = e.target.result;
                container.innerHTML = `<pre style="white-space:pre-wrap;word-break:break-all;font-size:13px;line-height:1.6;font-family:Consolas,monospace;">${escapeHtml(text)}</pre>`;
            };
            reader.readAsText(item.file);
        } else if (ext === 'docx') {
            // ===== DOCX 预览: 使用 mammoth.js =====
            renderDocxPreview(item.file, container);
        } else if (['xlsx', 'xls'].includes(ext)) {
            // ===== Excel 预览: 使用 SheetJS =====
            renderExcelPreview(item.file, container);
        } else if (['pptx', 'ppt'].includes(ext)) {
            // ===== PPT 预览: 显示提取的文本内容 =====
            renderPptPreview(item, container, ext);
        } else if (ext === 'doc') {
            // ===== DOC 预览: 显示转换后的文本摘要 =====
            renderDocPreview(item, container);
        } else {
            // 其他未知类型
            const color = typeColors[ext] || '#999';
            container.innerHTML = `
                <div class="no-preview">
                    <div class="file-icon" style="background:${color};width:64px;height:64px;font-size:20px;border-radius:12px;">${ext.toUpperCase()}</div>
                    <p style="margin-top:16px;font-size:15px;font-weight:600;">${item.file.name}</p>
                    <p style="margin-top:8px;">此文件类型不支持浏览器内直接预览</p>
                    <p style="margin-top:4px;font-size:12px;color:#bbb;">文件大小: ${formatSize(item.file.size)}</p>
                </div>
            `;
        }
    }

    // ===== DOCX 预览 (mammoth.js) =====
    async function renderDocxPreview(file, container) {
        container.innerHTML = `<div class="office-preview-loading"><span class="spinner-lg"></span> 正在解析 DOCX 文件...</div>`;

        try {
            const arrayBuffer = await file.arrayBuffer();
            const result = await mammoth.convertToHtml({ arrayBuffer: arrayBuffer }, {
                styleMap: [
                    "p[style-name='Heading 1'] => h1:fresh",
                    "p[style-name='Heading 2'] => h2:fresh",
                    "p[style-name='Heading 3'] => h3:fresh",
                    "p[style-name='Heading 4'] => h4:fresh",
                ]
            });
            container.innerHTML = `<div class="office-preview-container">${result.value}</div>`;

            // 如果有警告信息
            if (result.messages && result.messages.length > 0) {
                console.log('Mammoth warnings:', result.messages);
            }
        } catch (e) {
            console.error('DOCX preview failed:', e);
            container.innerHTML = `
                <div class="no-preview">
                    <div class="icon">📄</div>
                    <p style="margin-top:8px;font-weight:600;">DOCX 预览加载失败</p>
                    <p style="margin-top:4px;font-size:12px;color:#bbb;">${e.message || '未知错误'}</p>
                    <p style="margin-top:8px;font-size:13px;">请查看右侧的 Markdown 转换结果</p>
                </div>
            `;
        }
    }

    // ===== Excel 预览 (SheetJS) =====
    async function renderExcelPreview(file, container) {
        container.innerHTML = `<div class="office-preview-loading"><span class="spinner-lg"></span> 正在解析 Excel 文件...</div>`;

        try {
            const arrayBuffer = await file.arrayBuffer();
            const workbook = XLSX.read(arrayBuffer, { type: 'array' });
            const sheetNames = workbook.SheetNames;

            if (sheetNames.length === 0) {
                container.innerHTML = `<div class="no-preview"><p>Excel 文件为空</p></div>`;
                return;
            }

            // 构建 Sheet 标签页 + 表格内容
            let html = '<div class="office-preview-container">';

            // Sheet 标签
            if (sheetNames.length > 1) {
                html += '<div class="sheet-tabs">';
                sheetNames.forEach((name, idx) => {
                    html += `<div class="sheet-tab ${idx === 0 ? 'active' : ''}" 
                                 onclick="switchSheetTab(${idx}, this)">${escapeHtml(name)}</div>`;
                });
                html += '</div>';
            }

            // 每个 Sheet 的表格
            sheetNames.forEach((name, idx) => {
                const sheet = workbook.Sheets[name];
                const tableHtml = XLSX.utils.sheet_to_html(sheet, { id: `sheet-table-${idx}` });
                html += `<div class="sheet-content" id="sheet-content-${idx}" style="${idx > 0 ? 'display:none;' : ''}">`;
                html += tableHtml;
                html += '</div>';
            });

            html += '</div>';
            container.innerHTML = html;

        } catch (e) {
            console.error('Excel preview failed:', e);
            container.innerHTML = `
                <div class="no-preview">
                    <div class="icon">📊</div>
                    <p style="margin-top:8px;font-weight:600;">Excel 预览加载失败</p>
                    <p style="margin-top:4px;font-size:12px;color:#bbb;">${e.message || '未知错误'}</p>
                    <p style="margin-top:8px;font-size:13px;">请查看右侧的 Markdown 转换结果</p>
                </div>
            `;
        }
    }

    // Sheet 标签切换
    function switchSheetTab(idx, tabEl) {
        // 切换标签样式
        document.querySelectorAll('.sheet-tab').forEach(t => t.classList.remove('active'));
        tabEl.classList.add('active');
        // 切换内容
        document.querySelectorAll('.sheet-content').forEach((el, i) => {
            el.style.display = i === idx ? '' : 'none';
        });
    }

    // ===== PPT 预览 =====
    function renderPptPreview(item, container, ext) {
        // PPT/PPTX 无法在浏览器中直接渲染, 但我们可以展示文本摘要
        const markdown = item.result ? item.result.markdown : '';
        if (markdown) {
            container.innerHTML = `
                <div class="office-preview-container">
                    <div style="text-align:center;padding:12px;background:#fff7e6;border-radius:8px;margin-bottom:16px;">
                        <span style="color:#fa8c16;font-weight:600;">📊 PPT 内容预览</span>
                        <span style="color:#999;font-size:12px;margin-left:8px;">基于转换结果渲染</span>
                    </div>
                    <div class="markdown-body">${marked.parse(markdown)}</div>
                </div>
            `;
            // 高亮代码
            container.querySelectorAll('pre code').forEach(block => hljs.highlightElement(block));
        } else {
            const color = typeColors[ext] || '#d24726';
            container.innerHTML = `
                <div class="no-preview">
                    <div class="file-icon" style="background:${color};width:64px;height:64px;font-size:20px;border-radius:12px;">${ext.toUpperCase()}</div>
                    <p style="margin-top:16px;font-size:15px;font-weight:600;">${item.file.name}</p>
                    <p style="margin-top:8px;">PPT 文件暂不支持实时预览</p>
                    <p style="margin-top:4px;font-size:12px;color:#bbb;">请查看右侧的 Markdown 转换结果</p>
                </div>
            `;
        }
    }

    // ===== DOC 预览 =====
    function renderDocPreview(item, container) {
        const markdown = item.result ? item.result.markdown : '';
        if (markdown) {
            container.innerHTML = `
                <div class="office-preview-container">
                    <div style="text-align:center;padding:12px;background:#e6f7ff;border-radius:8px;margin-bottom:16px;">
                        <span style="color:#1890ff;font-weight:600;">📝 DOC 内容预览</span>
                        <span style="color:#999;font-size:12px;margin-left:8px;">基于转换结果渲染</span>
                    </div>
                    <div class="markdown-body">${marked.parse(markdown)}</div>
                </div>
            `;
            container.querySelectorAll('pre code').forEach(block => hljs.highlightElement(block));
            // 渲染数学公式
            renderKatexMath(container);
        } else {
            container.innerHTML = `
                <div class="no-preview">
                    <div class="file-icon" style="background:#2b579a;width:64px;height:64px;font-size:20px;border-radius:12px;">DOC</div>
                    <p style="margin-top:16px;font-size:15px;font-weight:600;">${item.file.name}</p>
                    <p style="margin-top:8px;">DOC 格式暂不支持浏览器实时预览</p>
                    <p style="margin-top:4px;font-size:12px;color:#bbb;">请查看右侧的 Markdown 转换结果</p>
                </div>
            `;
        }
    }

    function renderMdPreview(markdown, mode) {
        const container = document.getElementById('mdPreviewContent');
        if (mode === 'rendered') {
            container.innerHTML = `<div class="markdown-body">${marked.parse(markdown || '')}</div>`;
            // 高亮代码块
            container.querySelectorAll('pre code').forEach(block => hljs.highlightElement(block));
            // 渲染 LaTeX 数学公式
            renderKatexMath(container);
        } else {
            container.innerHTML = `<div class="md-source">${escapeHtml(markdown || '')}</div>`;
        }
    }

    /**
     * 使用 KaTeX 渲染元素内的数学公式
     */
    function renderKatexMath(element) {
        if (typeof window.renderMathInElement === 'function' && typeof katex !== 'undefined') {
            try {
                window.renderMathInElement(element, {
                    delimiters: [
                        {left: '$$', right: '$$', display: true},
                        {left: '$', right: '$', display: false},
                        {left: '\\(', right: '\\)', display: false},
                        {left: '\\[', right: '\\]', display: true}
                    ],
                    throwOnError: false,
                    errorColor: '#cc0000'
                });
            } catch (e) {
                console.warn('KaTeX 渲染失败:', e);
            }
        }
    }

    function switchMdTab(mode, tabEl) {
        document.querySelectorAll('.pane-tab').forEach(t => t.classList.remove('active'));
        tabEl.classList.add('active');
        renderMdPreview(window._currentPreviewMd, mode);
    }

    // ==================== 下载 Markdown ====================
    function downloadMd(id) {
        const item = fileList.find(f => f.id === id);
        if (!item || !item.result) return;

        const mdContent = item.result.markdown || '';
        const blob = new Blob([mdContent], { type: 'text/markdown;charset=utf-8' });
        const url = URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = item.file.name.replace(/\.[^.]+$/, '') + '.md';
        document.body.appendChild(a);
        a.click();
        document.body.removeChild(a);
        URL.revokeObjectURL(url);
    }

    // ==================== 工具函数 ====================
    function clearAll() {
        fileList.length = 0;
        renderFileList();
    }

    function getExtension(name) {
        return (name || '').split('.').pop().toLowerCase();
    }

    function formatSize(bytes) {
        if (bytes < 1024) return bytes + ' B';
        if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB';
        return (bytes / (1024 * 1024)).toFixed(1) + ' MB';
    }

    function truncate(str, len) {
        return str.length > len ? str.substring(0, len - 3) + '...' : str;
    }

    function escapeHtml(str) {
        const div = document.createElement('div');
        div.textContent = str;
        return div.innerHTML;
    }

    // ESC 关闭弹窗
    document.addEventListener('keydown', (e) => {
        if (e.key === 'Escape') closePreview();
    });
    // 点击遮罩关闭
    document.getElementById('previewModal').addEventListener('click', (e) => {
        if (e.target === e.currentTarget) closePreview();
    });
</script>

</body>
</html>

```

Now let me also update the PptxMarkdownConverter to improve text structure preservation:

```java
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
                            String text = paragraph.getText().trim();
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

```

Now let me verify the project compiles correctly:

The issue is that `HSLFTextParagraph.getText()` is a static method requiring a list parameter. Let me fix this:

```java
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

```

编译成功！让我更新任务状态：

所有修改已完成并编译通过。让我做一下最终检查，确保 `ConvertResult` 中新增的 `images` 字段在响应中正确返回：

好的，`ConvertResponse` 已经包含了 `images` 字段。让我再确认一下最终所有文件的状态是一致的，做个快速验证：

编译完全通过。下面是本次优化的完整总结：

---

## 优化完成总结

### 1. 前端 Office 文件预览支持 ✅

**修改文件**: `src/main/resources/static/index.html`

- **DOCX 预览**: 集成 [mammoth.js](https://cdn.jsdelivr.net/npm/mammoth/) CDN，可以在浏览器中直接解析 `.docx` 文件并渲染为 HTML 预览
- **XLSX/XLS 预览**: 集成 [SheetJS](https://cdn.jsdelivr.net/npm/xlsx/) CDN，支持读取 Excel 文件并以 HTML 表格形式展示，多 Sheet 支持标签页切换
- **PPT/PPTX 预览**: 利用已转换的 Markdown 内容进行渲染预览
- **DOC 预览**: 同样利用转换后的 Markdown 渲染预览

### 2. 文档层次结构保留 ✅

**PDF 结构保留** (`PdfMarkdownConverter.java`):
- 创建了自定义 `StructuredTextStripper`，在提取文本的同时收集每行的 **字体大小、位置、粗体信息**
- 通过统计字号频率确定正文字号，字号比正文大的行自动识别为标题（h1~h4）
- 通过正则模式匹配检测 **无序列表**（`• · ● - *` 等）和 **有序列表**（`1. 2. a) b)` 等）

**DOCX 结构保留** (`DocxMarkdownConverter.java`):
- 通过 `getNumID()` / `getNumIlvl()` / `getNumFmt()` 检测列表项及嵌套层级
- 区分有序/无序列表并正确输出带缩进的 Markdown 列表
- 保留粗体 `**text**`、斜体 `*text*`、删除线 `~~text~~`、等宽字体 `` `code` `` 等格式

**PPT 结构保留** (`PptxMarkdownConverter.java`):
- 识别标题占位符和正文，正确映射标题层级
- 检测幻灯片中的列表缩进级别（`indentLevel`）和项目符号（`isBullet`）
- 保留文本格式（粗体、斜体、删除线）

### 3. 数学公式 → LaTeX 转换 ✅

**新建文件**: `converter/util/OmmlToLatexConverter.java`

- 完整实现了 Office Math Markup Language (OMML) → LaTeX 的转换器
- 支持 20+ 种 OMML 元素：分数 `\frac{}{}`、根号 `\sqrt{}`、上下标 `^{}_{}` 、求和/积分 `\sum \int`、括号分隔符、矩阵、方程组、函数、重音符号等
- 包含 100+ 个 Unicode 数学字符到 LaTeX 命令的映射（希腊字母、运算符、关系符等）

**DOCX 数学公式**: 在 `DocxMarkdownConverter` 中通过 `XmlCursor` 检测 `m:oMath` 元素，调用 `OmmlToLatexConverter` 转换后以 `$...$`（行内）或 `$$...$$`（块级）插入 Markdown

**PDF 数学符号**: 在 `PdfMarkdownConverter` 中检测常见数学 Unicode 字符并转换为 LaTeX 格式

**前端渲染**: 集成 [KaTeX](https://cdn.jsdelivr.net/npm/katex/) CDN，在 Markdown 渲染预览中自动识别并渲染 `$...$` 和 `$$...$$` 数学公式

### 4. 图片占位 / 内联引用 ✅

**DOCX 图片内联** (`DocxMarkdownConverter.java`):
- 预先保存所有图片并建立 `文件名 → Web路径` 映射
- 在处理段落 Run 时检测 `getEmbeddedPictures()` 和 `CTDrawing` 绘图元素
- 在文档流的正确位置插入 `![图片](/images/filename/image_N.ext)` 引用

**PDF 图片提取** (`PdfMarkdownConverter.java`):
- 从每页的 `PDResources` 中提取 `PDImageXObject` 图片
- 过滤小于 50×50 像素的装饰性图片
- 保存到输出目录并在对应页面文本后插入图片引用

**图片访问** (`WebConfig.java`):
- 新增静态资源映射 `/images/**` → `./output/images/`
- 使提取的图片可通过 HTTP 直接访问

### 5. 工具增强

**`MarkdownBuilder.java`** 新增方法:
- `listItem(int indent, String text)` — 带缩进的无序列表项
- `orderedListItem(int/indent, int number, String text)` — 有序列表项
- `endList()` — 结束列表
- `inlineMath(String latex)` — 行内数学公式
- `displayMath(String latex)` — 块级数学公式
- `imagePlaceholder(String altText, String fileName)` — 图片占位符

---

**User**

继续，在上面的修复中，我发现：1.PDF解析后虽保留了层次结构，但解析出的标题是不是都应该比对应的 第X页 要小一级啊，因为现在解析出的标题是直接# 开头的一级标题，而自动添加的 ## 第2页 是二级标题开始的；2. 对于json类型的文件，我看到转换后的效果不是我想要的，我想要的是在markdown文件中用``````包括的json原数据即可 无需转为标题那种结构，如原数据为：
{
    "type": "object",
    "properties": {
        "name": { "type": "string" },
        "sku": { "type": "string" },
        "price": { "type": "number", "minimum": 0 },
        "shipTo": {
            "type": "object",
            "properties": {
                "name": { "type": "string" },
                "address": { "type": "string" },
                "city": { "type": "string" },
                "state": { "type": "string" },
                "zip": { "type": "string" }
                }
        },
        "billTo": {
            "type": "object",
            "properties": {
                "name": { "type": "string" },
                "address": { "type": "string" },
                "city": { "type": "string" },
                "state": { "type": "string" },
                "zip": { "type": "string" }
                }
        }
    }
}
转换后的markdown的格式应该类似为:
```json
{
    "type": "object",
    "properties": {
        "name": { "type": "string" },
        "sku": { "type": "string" },
        "price": { "type": "number", "minimum": 0 },
        "shipTo": {
            "type": "object",
            "properties": {
                "name": { "type": "string" },
                "address": { "type": "string" },
                "city": { "type": "string" },
                "state": { "type": "string" },
                "zip": { "type": "string" }
                }
        },
        "billTo": {
            "type": "object",
            "properties": {
                "name": { "type": "string" },
                "address": { "type": "string" },
                "city": { "type": "string" },
                "state": { "type": "string" },
                "zip": { "type": "string" }
                }
        }
    }
}
```
另外，我还有一个问题，在这个项目中用户上传的文件以及转换后的markdown文件都去哪了，保存到了哪个目录下了吗？我怎么没找到

---

**Cursor**

现在让我查看 PDF 转换器中标题级别偏移的关键代码：

现在我看到了问题。`processStructuredText` 方法中标题级别是从 `determineHeadingLevel` 返回的（1-4），但当多页 PDF 使用了 `## 第X页`（h2）作为页标题时，内容中的标题应该从 h3 开始。需要传入一个偏移量。让我看 `processStructuredText` 完整逻辑：

现在我清楚了所有需要修改的地方。开始修复：

**问题1**: PDF 标题级别偏移——多页时 `## 第X页` 是 h2，检测到的标题需要 +2 偏移（至少从 h3 开始）

**问题2**: JSON 转换器改为直接用代码块包裹原始内容

```java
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

                    if (totalPages > 1) {
                        md.heading(2, "第 " + pageNumber + " 页");
                    }

                    // 结构化处理: 根据字体大小识别标题和列表
                    processStructuredText(extractedText, lineInfos, md);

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

```

Now update the heading level calculation in `processStructuredText` to apply the offset:

```java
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

                    if (totalPages > 1) {
                        md.heading(2, "第 " + pageNumber + " 页");
                    }

                    // 结构化处理: 根据字体大小识别标题和列表
                    processStructuredText(extractedText, lineInfos, md);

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

```

Now update the caller to pass the offset parameter:

```java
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

```

Now fix the JSON converter to simply wrap the raw content in a code block:

```java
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

```

Now let me verify the build:

编译通过。

所有修改已完成并编译通过，以下是具体变更说明：

---

### ✅ 1. PDF 标题层级偏移修复

在 `PdfMarkdownConverter.java` 中，当 PDF 有多页时，`## 第X页` 作为二级标题输出，检测到的内容标题会额外偏移 +2 级。即：

- 原来检测为 h1（`#`）的标题 → 现在输出为 h3（`###`）
- 原来检测为 h2（`##`）的标题 → 现在输出为 h4（`####`）
- 以此类推，最大不超过 h6

这样保证了内容标题始终是 `## 第X页` 的下级。单页 PDF 不受影响（偏移量为 0）。

### ✅ 2. JSON 转换器简化

`JsonMarkdownConverter.java` 已完全重写，不再将 JSON 对象拆解为标题+列表结构，而是：

- 先尝试格式化（美化缩进）JSON
- 直接用 ` ```json ` 代码块包裹原始 JSON 数据
- 如果 JSON 格式不规范（解析失败），保留原始内容

转换结果就是你期望的样子：

````markdown
```json
{
    "type": "object",
    "properties": {
        "name": { "type": "string" },
        ...
    }
}
```
````

### ✅ 3. 关于文件存储位置的回答

在当前项目中，**用户上传的文件和转换后的 Markdown 文件都没有持久化保存到磁盘**。工作流程如下：

1. **上传的文件**：通过 `MultipartFile` 以 `InputStream` 的形式在内存中读取，转换完成后流关闭，临时文件由 Spring 自动清理
2. **转换后的 Markdown**：作为字符串直接放在 `ConvertResult` 对象中，通过 API 响应（JSON）返回给前端，前端再提供下载功能
3. **唯一保存到磁盘的是提取出的图片**：保存路径由配置项 `file2markdown.image-output-dir` 控制

所以你找不到保存的文件是正常的——它们本来就没有保存。如果你需要将上传文件和转换结果持久化保存到某个目录，可以告诉我，我来帮你加上这个功能。

```markdown

{
    "type": "object",
    "properties": {
        "name": { "type": "string" },
        ...
    }
}
```

```plaintext

### ✅ 3. 关于文件存储位置的回答

在当前项目中，**用户上传的文件和转换后的 Markdown 文件都没有持久化保存到磁盘**。工作流程如下：

1. **上传的文件**：通过 `MultipartFile` 以 `InputStream` 的形式在内存中读取，转换完成后流关闭，临时文件由 Spring 自动清理
2. **转换后的 Markdown**：作为字符串直接放在 `ConvertResult` 对象中，通过 API 响应（JSON）返回给前端，前端再提供下载功能
3. **唯一保存到磁盘的是提取出的图片**：保存路径由配置项 `file2markdown.image-output-dir` 控制

所以你找不到保存的文件是正常的——它们本来就没有保存。如果你需要将上传文件和转换结果持久化保存到某个目录，可以告诉我，我来帮你加上这个功能。
```

