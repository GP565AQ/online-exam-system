package com.exam.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.exam.entity.ExamRecord;

import java.util.List;

public interface StatisticsService {
    /** 按考试聚合统计 */
    List<com.exam.vo.StatisticsVO> overview();
    /** 分页查询考试记录 */
    IPage<ExamRecord> records(Integer current, Integer size, Long paperId, Long userId, String status);
}
