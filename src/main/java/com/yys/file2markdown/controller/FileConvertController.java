package com.yys.file2markdown.controller;

import com.yys.file2markdown.converter.ConvertResult;
import com.yys.file2markdown.model.ConvertResponse;
import com.yys.file2markdown.service.FileConvertService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 文件转 Markdown REST API 控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/convert")
@RequiredArgsConstructor
public class FileConvertController {

    private final FileConvertService fileConvertService;

    /**
     * 转换单个文件
     *
     * @param file 上传的文件
     * @return 转换结果 (包含 Markdown 内容)
     */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ConvertResponse> convertFile(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(ConvertResponse.fail("上传文件为空"));
        }

        log.info("收到文件转换请求: {} ({}bytes)", file.getOriginalFilename(), file.getSize());

        ConvertResult result = fileConvertService.convertFile(file);
        return ResponseEntity.ok(ConvertResponse.fromResult(result));
    }

    /**
     * 批量转换文件
     *
     * @param files 上传的多个文件
     * @return 转换结果列表
     */
    @PostMapping(value = "/batch", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> convertFiles(@RequestParam("files") List<MultipartFile> files) {
        if (files == null || files.isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("success", false, "message", "上传文件列表为空"));
        }

        log.info("收到批量转换请求: {} 个文件", files.size());

        List<ConvertResult> results = fileConvertService.convertFiles(files);

        List<ConvertResponse> responses = results.stream()
                .map(ConvertResponse::fromResult)
                .collect(Collectors.toList());

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("success", true);
        body.put("total", files.size());
        body.put("results", responses);

        return ResponseEntity.ok(body);
    }

    /**
     * 获取支持的文件类型列表
     */
    @GetMapping("/supported-types")
    public ResponseEntity<Map<String, Object>> getSupportedTypes() {
        Set<String> types = fileConvertService.getSupportedTypes();

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("success", true);
        body.put("count", types.size());
        body.put("types", types.stream().sorted().toList());

        return ResponseEntity.ok(body);
    }

    /**
     * 健康检查
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", "UP");
        body.put("service", "file2markdown");
        body.put("supportedTypes", fileConvertService.getSupportedTypes().size());
        return ResponseEntity.ok(body);
    }
}

