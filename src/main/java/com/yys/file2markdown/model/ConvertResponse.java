package com.yys.file2markdown.model;

import com.yys.file2markdown.converter.ConvertResult;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 文件转换 API 响应体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConvertResponse {

    /** 是否成功 */
    private boolean success;

    /** 提示信息 */
    private String message;

    /** 原始文件名 */
    private String fileName;

    /** 文件类型 */
    private String fileType;

    /** 转换后的 Markdown 内容 */
    private String markdown;

    /** 提取出的图片列表 */
    private List<String> images;

    /** 转换耗时(毫秒) */
    private Long convertTimeMs;

    public static ConvertResponse fromResult(ConvertResult result) {
        return ConvertResponse.builder()
                .success(true)
                .message("转换成功")
                .fileName(result.getFileName())
                .fileType(result.getFileType())
                .markdown(result.getMarkdown())
                .images(result.getImages())
                .convertTimeMs(result.getConvertTimeMs())
                .build();
    }

    public static ConvertResponse fail(String message) {
        return ConvertResponse.builder()
                .success(false)
                .message(message)
                .build();
    }
}

