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

