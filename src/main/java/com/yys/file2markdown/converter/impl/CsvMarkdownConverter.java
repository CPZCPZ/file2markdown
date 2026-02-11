package com.yys.file2markdown.converter.impl;

import com.yys.file2markdown.converter.ConvertResult;
import com.yys.file2markdown.converter.FileConverter;
import com.yys.file2markdown.converter.util.EncodingDetector;
import com.yys.file2markdown.converter.util.MarkdownBuilder;
import com.yys.file2markdown.converter.util.TableToMarkdown;
import com.yys.file2markdown.exception.ConversionException;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.stereotype.Component;

import java.io.*;
import java.nio.charset.Charset;
import java.util.*;

/**
 * CSV 文件转 Markdown 转换器
 * <p>
 * 参考 Python 实现: csv_loader.py
 * 使用 Apache Commons CSV 解析，自动检测文件编码。
 * </p>
 */
@Slf4j
@Component
public class CsvMarkdownConverter implements FileConverter {

    @Override
    public Set<String> supportedExtensions() {
        return Set.of("csv");
    }

    @Override
    public ConvertResult convert(InputStream inputStream, String fileName) throws ConversionException {
        long start = System.currentTimeMillis();

        try {
            byte[] bytes = inputStream.readAllBytes();
            Charset charset = EncodingDetector.detect(bytes);
            log.debug("CSV [{}] 检测编码: {}", fileName, charset.name());

            String content = new String(bytes, charset);

            // 解析 CSV
            CSVFormat format = CSVFormat.DEFAULT.builder()
                    .setHeader()
                    .setSkipHeaderRecord(true)
                    .setIgnoreEmptyLines(true)
                    .setTrim(true)
                    .build();

            List<List<String>> tableData = new ArrayList<>();

            try (CSVParser parser = CSVParser.parse(content, format)) {
                // 表头
                List<String> headers = parser.getHeaderNames();
                if (!headers.isEmpty()) {
                    tableData.add(new ArrayList<>(headers));
                }

                // 数据行
                for (CSVRecord record : parser) {
                    List<String> row = new ArrayList<>();
                    for (int i = 0; i < record.size(); i++) {
                        row.add(TableToMarkdown.cleanCellContent(record.get(i)));
                    }
                    tableData.add(row);
                }
            }

            MarkdownBuilder md = new MarkdownBuilder();
            md.heading(1, "CSV 文件: " + fileName);

            if (tableData.size() > 1) {
                md.tableRaw(TableToMarkdown.convert(tableData));
            } else {
                md.paragraph("(CSV 文件为空或只有表头)");
            }

            return ConvertResult.builder()
                    .markdown(md.build())
                    .fileName(fileName)
                    .fileType("csv")
                    .convertTimeMs(System.currentTimeMillis() - start)
                    .build();

        } catch (Exception e) {
            throw new ConversionException("CSV 文件转换失败: " + fileName, e);
        }
    }
}

