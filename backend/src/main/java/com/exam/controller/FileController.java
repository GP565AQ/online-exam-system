package com.exam.controller;

import com.exam.common.Result;
import com.exam.util.FileStorageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@Tag(name = "文件存储")
@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
public class FileController {

    private final FileStorageService fileStorageService;

    @Operation(summary = "上传文件到 MinIO")
    @PostMapping("/upload")
    public Result<String> upload(@RequestParam("file") MultipartFile file) {
        return Result.ok(fileStorageService.upload(file));
    }

    @Operation(summary = "获取文件访问 URL")
    @GetMapping("/url")
    public Result<String> url(@RequestParam String objectName) {
        return Result.ok(fileStorageService.getUrl(objectName));
    }
}
