package com.exam.controller;

import com.exam.common.Result;
import com.exam.dto.ExamSubmitDTO;
import com.exam.dto.SaveAnswerDTO;
import com.exam.entity.ExamRecord;
import com.exam.service.ExamService;
import com.exam.vo.ExamResultVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "考试与作答")
@RestController
@RequestMapping("/api/exams")
@RequiredArgsConstructor
public class ExamController {

    private final ExamService examService;

    @Operation(summary = "开始考试（防重复开考）")
    @PostMapping("/start/{paperId}")
    public Result<Long> start(@PathVariable Long paperId) {
        return Result.ok(examService.startExam(paperId));
    }

    @Operation(summary = "暂存答案")
    @PostMapping("/{recordId}/answer")
    public Result<Void> saveAnswer(@PathVariable Long recordId, @Valid @RequestBody SaveAnswerDTO dto) {
        examService.saveAnswer(recordId, dto);
        return Result.ok();
    }

    @Operation(summary = "交卷并自动判卷")
    @PostMapping("/submit")
    public Result<ExamResultVO> submit(@Valid @RequestBody ExamSubmitDTO dto) {
        return Result.ok(examService.submit(dto));
    }

    @Operation(summary = "查询考试结果")
    @GetMapping("/{recordId}/result")
    public Result<ExamResultVO> result(@PathVariable Long recordId) {
        return Result.ok(examService.result(recordId));
    }

    @Operation(summary = "我的考试记录")
    @GetMapping("/records")
    public Result<List<ExamRecord>> myRecords() {
        return Result.ok(examService.myRecords());
    }
}
