package com.exam.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import java.util.List;

@Data
public class PaperCreateDTO {
    @NotBlank(message = "试卷名称不能为空")
    private String name;
    private Integer duration;
    /** MANUAL / RANDOM */
    private String createType;
    /** 手工组卷的题目列表 */
    private List<PaperQuestionDTO> questions;
    /** 随机组卷规则 */
    private List<RandomRuleDTO> rules;

    @Data
    public static class PaperQuestionDTO {
        private Long questionId;
        private Integer score;
    }

    @Data
    public static class RandomRuleDTO {
        private Long categoryId;
        private String type;
        private Integer count;
        private Integer score;
    }
}
