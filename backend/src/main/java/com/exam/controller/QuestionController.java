package com.exam.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.exam.common.PageResult;
import com.exam.common.Result;
import com.exam.dto.QuestionDTO;
import com.exam.dto.QuestionImportDTO;
import com.exam.dto.QuestionQueryDTO;
import com.exam.entity.QuestionCategory;
import com.exam.security.RequireRole;
import com.exam.service.QuestionService;
import com.exam.vo.QuestionVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Tag(name = "题目管理")
@RestController
@RequestMapping("/api/questions")
@RequiredArgsConstructor
public class QuestionController {

    private final QuestionService questionService;

    @Operation(summary = "分页查询题目")
    @GetMapping
    public Result<PageResult<QuestionVO>> page(QuestionQueryDTO query) {
        IPage<QuestionVO> page = questionService.page(query);
        return Result.ok(PageResult.of(page));
    }

    @Operation(summary = "题目详情")
    @GetMapping("/{id}")
    public Result<QuestionVO> detail(@PathVariable Long id) {
        return Result.ok(questionService.detail(id));
    }

    @Operation(summary = "新增题目")
    @PostMapping
    @RequireRole({"ADMIN", "TEACHER"})
    public Result<Long> create(@Valid @RequestBody QuestionDTO dto) {
        return Result.ok(questionService.create(dto));
    }

    @Operation(summary = "更新题目")
    @PutMapping
    @RequireRole({"ADMIN", "TEACHER"})
    public Result<Void> update(@Valid @RequestBody QuestionDTO dto) {
        questionService.update(dto);
        return Result.ok();
    }

    @Operation(summary = "删除题目")
    @DeleteMapping("/{id}")
    @RequireRole({"ADMIN", "TEACHER"})
    public Result<Void> delete(@PathVariable Long id) {
        questionService.delete(id);
        return Result.ok();
    }

    @Operation(summary = "Excel 批量导入题目（1000条≤30s）")
    @PostMapping("/import")
    @RequireRole({"ADMIN", "TEACHER"})
    public Result<Integer> importQuestions(@RequestParam("file") MultipartFile file) {
        try {
            List<QuestionImportDTO> rows = com.alibaba.excel.EasyExcel.read(
                    file.getInputStream(), QuestionImportDTO.class, null).sheet().doReadSync();
            return Result.ok(questionService.batchImport(rows));
        } catch (java.io.IOException e) {
            throw new com.exam.common.BusinessException(500, "读取 Excel 文件失败: " + e.getMessage());
        }
    }

    @Operation(summary = "题目分类列表")
    @GetMapping("/categories")
    public Result<List<QuestionCategory>> categories() {
        return Result.ok(questionService.listCategories());
    }

    @Operation(summary = "新增分类")
    @PostMapping("/categories")
    @RequireRole({"ADMIN", "TEACHER"})
    public Result<Void> createCategory(@RequestParam String name,
                                       @RequestParam(required = false) String description,
                                       @RequestParam(required = false) Long parentId) {
        questionService.createCategory(name, description, parentId);
        return Result.ok();
    }
}
