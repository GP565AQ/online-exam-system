package com.exam.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.exam.common.PageResult;
import com.exam.common.Result;
import com.exam.security.RequireRole;
import com.exam.service.WrongQuestionService;
import com.exam.vo.WrongQuestionVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@Tag(name = "错题本")
@RestController
@RequestMapping("/api/wrong-questions")
@RequiredArgsConstructor
public class WrongQuestionController {

    private final WrongQuestionService wrongQuestionService;

    @Operation(summary = "分页查询错题（学生仅本人，教师/管理员可筛选学生）")
    @GetMapping
    @RequireRole({"ADMIN", "TEACHER", "STUDENT"})
    public Result<PageResult<WrongQuestionVO>> page(@RequestParam(required = false) Integer current,
                                                    @RequestParam(required = false) Integer size,
                                                    @RequestParam(required = false) Long studentId,
                                                    @RequestParam(required = false) Long paperId,
                                                    @RequestParam(required = false) Long questionId,
                                                    @RequestParam(required = false) String keyword) {
        IPage<WrongQuestionVO> page = wrongQuestionService.page(current, size, studentId, paperId, questionId, keyword);
        return Result.ok(PageResult.of(page));
    }

    @Operation(summary = "错题数量统计")
    @GetMapping("/summary")
    @RequireRole({"ADMIN", "TEACHER", "STUDENT"})
    public Result<Map<String, Long>> summary(@RequestParam(required = false) Long studentId) {
        return Result.ok(wrongQuestionService.summary(studentId));
    }
}
