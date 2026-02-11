package com.yys.file2markdown.converter;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * 文件转换结果
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConvertResult {

    /** 转换后的 Markdown 文本 */
    private String markdown;

    /** 提取出的图片路径列表 */
    @Builder.Default
    private List<String> images = new ArrayList<>();

    /** 原始文件名 */
    private String fileName;

    /** 文件类型 (扩展名) */
    private String fileType;

    /** 转换耗时 (毫秒) */
    private long convertTimeMs;
}

