package com.exam.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.exam.common.PageResult;
import com.exam.common.Result;
import com.exam.dto.PaperCreateDTO;
import com.exam.security.RequireRole;
import com.exam.service.ExamPaperService;
import com.exam.vo.ExamPaperVO;
import com.exam.vo.QuestionVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "试卷管理")
@RestController
@RequestMapping("/api/papers")
@RequiredArgsConstructor
public class PaperController {

    private final ExamPaperService paperService;

    @Operation(summary = "分页查询试卷")
    @GetMapping
    public Result<PageResult<ExamPaperVO>> page(@RequestParam(required = false) Integer current,
                                                @RequestParam(required = false) Integer size,
                                                @RequestParam(required = false) String keyword) {
        return Result.ok(PageResult.of(paperService.page(current, size, keyword)));
    }

    @Operation(summary = "试卷详情")
    @GetMapping("/{id}")
    public Result<ExamPaperVO> detail(@PathVariable Long id) {
        return Result.ok(paperService.detail(id));
    }

    @Operation(summary = "创建试卷（手工/随机组卷）")
    @PostMapping
    @RequireRole({"ADMIN", "TEACHER"})
    public Result<Long> create(@Valid @RequestBody PaperCreateDTO dto) {
        return Result.ok(paperService.create(dto));
    }

    @Operation(summary = "发布/下架试卷")
    @PutMapping("/{id}/status")
    @RequireRole({"ADMIN", "TEACHER"})
    public Result<Void> status(@PathVariable Long id, @RequestParam Integer status) {
        paperService.updateStatus(id, status);
        return Result.ok();
    }

    @Operation(summary = "删除试卷")
    @DeleteMapping("/{id}")
    @RequireRole({"ADMIN", "TEACHER"})
    public Result<Void> delete(@PathVariable Long id) {
        paperService.delete(id);
        return Result.ok();
    }

    @Operation(summary = "获取考试题目（不含答案）")
    @GetMapping("/{id}/questions")
    public Result<List<QuestionVO>> questions(@PathVariable Long id) {
        return Result.ok(paperService.questionsForExam(id));
    }
}
