package com.yys.file2markdown.converter.impl;

import com.yys.file2markdown.converter.ConvertResult;
import com.yys.file2markdown.converter.FileConverter;
import com.yys.file2markdown.converter.util.MarkdownBuilder;
import com.yys.file2markdown.converter.util.TableToMarkdown;
import com.yys.file2markdown.exception.ConversionException;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.util.*;

/**
 * Excel (xls / xlsx) 转 Markdown 转换器
 * <p>
 * 参考 Python 实现: spire_excel_processor.py
 * 使用 Apache POI XSSF (xlsx) / HSSF (xls)
 * </p>
 */
@Slf4j
@Component
public class XlsxMarkdownConverter implements FileConverter {

    @Override
    public Set<String> supportedExtensions() {
        return Set.of("xlsx", "xls");
    }

    @Override
    public ConvertResult convert(InputStream inputStream, String fileName) throws ConversionException {
        long start = System.currentTimeMillis();
        String ext = fileName.substring(fileName.lastIndexOf('.') + 1).toLowerCase();

        try {
            Workbook workbook;
            if ("xlsx".equals(ext)) {
                workbook = new XSSFWorkbook(inputStream);
            } else {
                workbook = new HSSFWorkbook(inputStream);
            }

            MarkdownBuilder md = new MarkdownBuilder();
            md.heading(1, "Excel 文件: " + fileName);

            DataFormatter dataFormatter = new DataFormatter();
            FormulaEvaluator formulaEvaluator = workbook.getCreationHelper().createFormulaEvaluator();
            // 忽略公式计算错误，避免整体失败
            formulaEvaluator.setIgnoreMissingWorkbooks(true);

            for (int i = 0; i < workbook.getNumberOfSheets(); i++) {
                Sheet sheet = workbook.getSheetAt(i);
                String sheetName = sheet.getSheetName();

                List<List<String>> sheetData = extractSheetData(sheet, dataFormatter, formulaEvaluator);
                if (sheetData.isEmpty()) continue;

                md.heading(2, sheetName);
                md.tableRaw(TableToMarkdown.convert(sheetData));
            }

            workbook.close();

            return ConvertResult.builder()
                    .markdown(md.build())
                    .fileName(fileName)
                    .fileType(ext)
                    .convertTimeMs(System.currentTimeMillis() - start)
                    .build();

        } catch (Exception e) {
            throw new ConversionException("Excel 文件转换失败: " + fileName, e);
        }
    }

    /**
     * 提取单个 Sheet 的数据为二维字符串列表
     */
    private List<List<String>> extractSheetData(Sheet sheet, DataFormatter dataFormatter,
                                                 FormulaEvaluator formulaEvaluator) {
        List<List<String>> data = new ArrayList<>();

        for (Row row : sheet) {
            List<String> rowData = new ArrayList<>();
            for (int c = 0; c < row.getLastCellNum(); c++) {
                Cell cell = row.getCell(c, Row.MissingCellPolicy.CREATE_NULL_AS_BLANK);
                String value = getCellValue(cell, dataFormatter, formulaEvaluator);
                rowData.add(TableToMarkdown.cleanCellContent(value));
            }
            data.add(rowData);
        }

        return data;
    }

    /**
     * 获取单元格的值, 处理公式求值
     */
    private String getCellValue(Cell cell, DataFormatter dataFormatter, FormulaEvaluator formulaEvaluator) {
        if (cell == null) return "";

        try {
            if (cell.getCellType() == CellType.FORMULA) {
                try {
                    CellValue cellValue = formulaEvaluator.evaluate(cell);
                    if (cellValue == null) return "";
                    return switch (cellValue.getCellType()) {
                        case NUMERIC -> dataFormatter.formatCellValue(cell, formulaEvaluator);
                        case STRING -> cellValue.getStringValue();
                        case BOOLEAN -> String.valueOf(cellValue.getBooleanValue());
                        case ERROR -> "";
                        default -> "";
                    };
                } catch (Exception e) {
                    // 公式计算失败, 返回公式本身
                    return cell.getCellFormula();
                }
            }
            return dataFormatter.formatCellValue(cell);
        } catch (Exception e) {
            return "";
        }
    }
}

