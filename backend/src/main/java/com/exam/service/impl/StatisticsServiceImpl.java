package com.exam.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.exam.entity.ExamPaper;
import com.exam.entity.ExamRecord;
import com.exam.mapper.ExamPaperMapper;
import com.exam.mapper.ExamRecordMapper;
import com.exam.service.StatisticsService;
import com.exam.vo.StatisticsVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StatisticsServiceImpl implements StatisticsService {

    private final ExamRecordMapper recordMapper;
    private final ExamPaperMapper paperMapper;

    /** 按考试聚合统计 */
    @Override
    public List<StatisticsVO> overview() {
        List<ExamRecord> records = recordMapper.selectList(new LambdaQueryWrapper<ExamRecord>()
                .in(ExamRecord::getStatus, "SUBMITTED", "GRADED"));
        Map<Long, List<ExamRecord>> grouped = records.stream()
                .collect(Collectors.groupingBy(ExamRecord::getPaperId));

        List<StatisticsVO> result = new ArrayList<>();
        for (Map.Entry<Long, List<ExamRecord>> entry : grouped.entrySet()) {
            List<ExamRecord> list = entry.getValue();
            StatisticsVO vo = new StatisticsVO();
            vo.setPaperId(entry.getKey());
            ExamPaper paper = paperMapper.selectById(entry.getKey());
            vo.setPaperName(paper != null ? paper.getName() : "");
            vo.setExamCount(list.size());
            IntSummaryStatistics stats = list.stream()
                    .filter(r -> r.getTotalScore() != null)
                    .mapToInt(ExamRecord::getTotalScore).summaryStatistics();
            vo.setAvgScore(stats.getCount() > 0 ? (int) Math.round(stats.getAverage()) : 0);
            vo.setMaxScore(stats.getCount() > 0 ? stats.getMax() : 0);
            vo.setMinScore(stats.getCount() > 0 ? stats.getMin() : 0);
            int fullScore = paper != null && paper.getTotalScore() != null ? paper.getTotalScore() : 100;
            long passCount = list.stream().filter(r -> r.getTotalScore() != null
                    && r.getTotalScore() >= fullScore * 0.6).count();
            vo.setPassRate(list.isEmpty() ? 0.0 : Math.round(passCount * 100.0 / list.size()) / 100.0);

            // 分数段分布
            List<StatisticsVO.ScoreDistribution> dist = new ArrayList<>();
            int[][] ranges = {{0, 59}, {60, 69}, {70, 79}, {80, 89}, {90, 100}};
            String[] labels = {"0-59", "60-69", "70-79", "80-89", "90-100"};
            for (int i = 0; i < ranges.length; i++) {
                final int lo = ranges[i][0], hi = ranges[i][1];
                long cnt = list.stream().filter(r -> r.getTotalScore() != null
                        && r.getTotalScore() >= lo && r.getTotalScore() <= hi).count();
                StatisticsVO.ScoreDistribution d = new StatisticsVO.ScoreDistribution();
                d.setRange(labels[i]);
                d.setCount((int) cnt);
                dist.add(d);
            }
            vo.setDistribution(dist);
            result.add(vo);
        }
        return result;
    }

    /** 分页查询考试记录：1000 条数据响应 ≤1 秒 */
    @Override
    public IPage<ExamRecord> records(Integer current, Integer size, Long paperId, Long userId, String status) {
        Page<ExamRecord> page = new Page<>(current == null ? 1 : current, size == null ? 20 : size);
        LambdaQueryWrapper<ExamRecord> w = new LambdaQueryWrapper<>();
        if (paperId != null) w.eq(ExamRecord::getPaperId, paperId);
        if (userId != null) w.eq(ExamRecord::getUserId, userId);
        if (StringUtils.hasText(status)) w.eq(ExamRecord::getStatus, status);
        w.orderByDesc(ExamRecord::getCreateTime);
        return recordMapper.selectPage(page, w);
    }
}
