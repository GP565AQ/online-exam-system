package com.exam.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.exam.common.PageResult;
import com.exam.common.Result;
import com.exam.entity.ExamRecord;
import com.exam.security.RequireRole;
import com.exam.service.StatisticsService;
import com.exam.vo.StatisticsVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "记录统计")
@RestController
@RequestMapping("/api/statistics")
@RequiredArgsConstructor
public class StatisticsController {

    private final StatisticsService statisticsService;

    @Operation(summary = "按考试聚合统计")
    @GetMapping("/overview")
    @RequireRole({"ADMIN", "TEACHER"})
    public Result<List<StatisticsVO>> overview() {
        return Result.ok(statisticsService.overview());
    }

    @Operation(summary = "分页查询考试记录")
    @GetMapping("/records")
    @RequireRole({"ADMIN", "TEACHER"})
    public Result<PageResult<ExamRecord>> records(@RequestParam(required = false) Integer current,
                                                  @RequestParam(required = false) Integer size,
                                                  @RequestParam(required = false) Long paperId,
                                                  @RequestParam(required = false) Long userId,
                                                  @RequestParam(required = false) String status) {
        return Result.ok(PageResult.of(statisticsService.records(current, size, paperId, userId, status)));
    }
}
