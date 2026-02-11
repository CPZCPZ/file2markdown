package com.yys.file2markdown.converter.util;

import org.mozilla.universalchardet.UniversalDetector;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

/**
 * 文件编码自动检测工具
 */
public final class EncodingDetector {

    private EncodingDetector() {
    }

    /**
     * 检测输入流的字符编码
     *
     * @param bytes 文件字节数组
     * @return 检测到的编码, 若检测失败则返回 UTF-8
     */
    public static Charset detect(byte[] bytes) {
        UniversalDetector detector = new UniversalDetector(null);
        detector.handleData(bytes, 0, Math.min(bytes.length, 4096));
        detector.dataEnd();
        String encoding = detector.getDetectedCharset();
        detector.reset();

        if (encoding != null) {
            try {
                return Charset.forName(encoding);
            } catch (Exception e) {
                // 编码名称不被识别, 回退 UTF-8
            }
        }
        return StandardCharsets.UTF_8;
    }
}

