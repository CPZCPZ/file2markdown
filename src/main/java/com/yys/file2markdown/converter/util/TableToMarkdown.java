package com.yys.file2markdown.converter.util;

import java.util.ArrayList;
import java.util.List;

/**
 * 表格数据转 Markdown 表格的工具类
 */
public final class TableToMarkdown {

    private TableToMarkdown() {
    }

    /**
     * 将二维字符串数据转为 Markdown 表格
     *
     * @param data 二维数据, 第一行为表头
     * @return Markdown 表格字符串
     */
    public static String convert(List<List<String>> data) {
        if (data == null || data.isEmpty()) {
            return "";
        }

        // 过滤空行
        List<List<String>> nonEmptyRows = new ArrayList<>();
        for (List<String> row : data) {
            if (row.stream().anyMatch(cell -> cell != null && !cell.isBlank())) {
                nonEmptyRows.add(row);
            }
        }
        if (nonEmptyRows.isEmpty()) {
            return "";
        }

        // 计算最大列数并补齐
        int maxCols = nonEmptyRows.stream().mapToInt(List::size).max().orElse(0);
        List<List<String>> paddedRows = new ArrayList<>();
        for (List<String> row : nonEmptyRows) {
            List<String> padded = new ArrayList<>(row);
            while (padded.size() < maxCols) {
                padded.add("");
            }
            // 清理 null 值
            for (int i = 0; i < padded.size(); i++) {
                if (padded.get(i) == null) {
                    padded.set(i, "");
                }
            }
            paddedRows.add(padded);
        }

        StringBuilder sb = new StringBuilder();

        // 表头
        List<String> headers = paddedRows.get(0);
        sb.append("| ").append(String.join(" | ", headers)).append(" |\n");

        // 分隔线
        sb.append("| ").append(String.join(" | ", headers.stream().map(h -> "---").toList())).append(" |\n");

        // 数据行
        for (int i = 1; i < paddedRows.size(); i++) {
            sb.append("| ").append(String.join(" | ", paddedRows.get(i))).append(" |\n");
        }

        return sb.toString();
    }

    /**
     * 清理单元格内容: 去除换行符、多余空格
     */
    public static String cleanCellContent(String content) {
        if (content == null) {
            return "";
        }
        return content.replaceAll("\\s+", " ").trim();
    }
}

