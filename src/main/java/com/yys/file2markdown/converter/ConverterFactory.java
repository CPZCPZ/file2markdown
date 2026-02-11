package com.yys.file2markdown.converter;

import com.yys.file2markdown.exception.UnsupportedFileTypeException;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 转换器工厂
 * <p>
 * 自动注入所有 FileConverter 实现类，根据文件扩展名分派到对应的转换器。
 * </p>
 */
@Component
public class ConverterFactory {

    private final Map<String, FileConverter> converterMap = new HashMap<>();

    /**
     * 通过 Spring 自动注入所有 FileConverter 实现
     */
    public ConverterFactory(List<FileConverter> converters) {
        for (FileConverter converter : converters) {
            for (String ext : converter.supportedExtensions()) {
                converterMap.put(ext.toLowerCase(), converter);
            }
        }
    }

    /**
     * 根据文件扩展名获取对应的转换器
     *
     * @param extension 文件扩展名 (不含点号)
     * @return 对应的转换器
     * @throws UnsupportedFileTypeException 如果该类型没有对应的转换器
     */
    public FileConverter getConverter(String extension) {
        FileConverter converter = converterMap.get(extension.toLowerCase());
        if (converter == null) {
            throw new UnsupportedFileTypeException("不支持的文件类型: " + extension);
        }
        return converter;
    }

    /**
     * 获取所有支持的文件扩展名
     */
    public Set<String> getSupportedExtensions() {
        return Collections.unmodifiableSet(converterMap.keySet());
    }

    /**
     * 从文件名中提取扩展名
     */
    public static String extractExtension(String fileName) {
        if (fileName == null || !fileName.contains(".")) {
            return "";
        }
        return fileName.substring(fileName.lastIndexOf('.') + 1).toLowerCase();
    }
}

