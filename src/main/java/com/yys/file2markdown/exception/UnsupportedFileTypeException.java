package com.yys.file2markdown.exception;

/**
 * 不支持的文件类型异常
 */
public class UnsupportedFileTypeException extends RuntimeException {

    public UnsupportedFileTypeException(String message) {
        super(message);
    }
}

