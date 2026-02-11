package com.yys.file2markdown.exception;

import com.yys.file2markdown.model.ConvertResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * 全局异常处理器
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(UnsupportedFileTypeException.class)
    public ResponseEntity<ConvertResponse> handleUnsupportedFileType(UnsupportedFileTypeException e) {
        log.warn("不支持的文件类型: {}", e.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ConvertResponse.fail(e.getMessage()));
    }

    @ExceptionHandler(ConversionException.class)
    public ResponseEntity<ConvertResponse> handleConversionException(ConversionException e) {
        log.error("文件转换失败: {}", e.getMessage(), e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ConvertResponse.fail("文件转换失败: " + e.getMessage()));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ConvertResponse> handleMaxUploadSize(MaxUploadSizeExceededException e) {
        log.warn("上传文件过大: {}", e.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ConvertResponse.fail("上传文件超过大小限制"));
    }

    /**
     * 处理静态资源找不到的异常 (如 favicon.ico)
     * 这是浏览器自动请求导致的, 属于正常现象, 只记录 DEBUG 日志
     */
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<Void> handleNoResourceFound(NoResourceFoundException e) {
        log.debug("静态资源未找到: {}", e.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ConvertResponse> handleGenericException(Exception e) {
        log.error("系统异常: {}", e.getMessage(), e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ConvertResponse.fail("系统内部错误: " + e.getMessage()));
    }
}

