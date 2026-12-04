package com.exam.vo;

import lombok.Data;
import java.util.List;

@Data
public class StatisticsVO {
    private Long paperId;
    private String paperName;
    private Integer examCount;
    private Integer avgScore;
    private Integer maxScore;
    private Integer minScore;
    private Double passRate;
    private List<ScoreDistribution> distribution;

    @Data
    public static class ScoreDistribution {
        private String range;
        private Integer count;
    }
}
