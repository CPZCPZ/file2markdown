package com.yys.file2markdown.service;

import com.yys.file2markdown.converter.ConvertResult;
import com.yys.file2markdown.converter.ConverterFactory;
import com.yys.file2markdown.converter.FileConverter;
import com.yys.file2markdown.exception.ConversionException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * 文件转换核心业务服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FileConvertService {

    private final ConverterFactory converterFactory;

    /**
     * 同步转换单个文件
     */
    public ConvertResult convertFile(MultipartFile file) {
        String fileName = file.getOriginalFilename();
        if (fileName == null || fileName.isBlank()) {
            throw new ConversionException("文件名为空");
        }

        String extension = ConverterFactory.extractExtension(fileName);
        log.info("开始转换文件: {} (类型: {})", fileName, extension);

        FileConverter converter = converterFactory.getConverter(extension);

        try (InputStream inputStream = file.getInputStream()) {
            ConvertResult result = converter.convert(inputStream, fileName);
            log.info("文件转换成功: {} (耗时: {}ms)", fileName, result.getConvertTimeMs());
            return result;
        } catch (ConversionException e) {
            throw e;
        } catch (Exception e) {
            throw new ConversionException("文件转换失败: " + fileName, e);
        }
    }

    /**
     * 异步转换单个文件
     */
    @Async("convertExecutor")
    public CompletableFuture<ConvertResult> convertFileAsync(MultipartFile file) {
        try {
            ConvertResult result = convertFile(file);
            return CompletableFuture.completedFuture(result);
        } catch (Exception e) {
            return CompletableFuture.failedFuture(e);
        }
    }

    /**
     * 批量转换文件
     */
    public List<ConvertResult> convertFiles(List<MultipartFile> files) {
        List<ConvertResult> results = new ArrayList<>();
        for (MultipartFile file : files) {
            try {
                results.add(convertFile(file));
            } catch (Exception e) {
                log.error("批量转换中文件失败: {}", file.getOriginalFilename(), e);
                results.add(ConvertResult.builder()
                        .fileName(file.getOriginalFilename())
                        .fileType(ConverterFactory.extractExtension(file.getOriginalFilename()))
                        .markdown("转换失败: " + e.getMessage())
                        .build());
            }
        }
        return results;
    }

    /**
     * 获取所有支持的文件类型
     */
    public Set<String> getSupportedTypes() {
        return converterFactory.getSupportedExtensions();
    }
}

