package com.yys.file2markdown.converter;

import com.yys.file2markdown.exception.ConversionException;

import java.io.InputStream;
import java.util.Set;

/**
 * 文件转 Markdown 转换器接口
 * <p>
 * 所有文件类型的转换器都需要实现此接口。
 * 使用策略模式，由 ConverterFactory 根据文件扩展名自动分派。
 * </p>
 */
public interface FileConverter {

    /**
     * 该转换器支持的文件扩展名集合 (小写, 不含点号, 如 "docx", "doc")
     */
    Set<String> supportedExtensions();

    /**
     * 执行文件转换
     *
     * @param inputStream 文件输入流
     * @param fileName    原始文件名
     * @return 转换结果, 包含 Markdown 文本和附属资源
     * @throws ConversionException 转换失败时抛出
     */
    ConvertResult convert(InputStream inputStream, String fileName) throws ConversionException;
}

