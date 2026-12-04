package com.exam.dto;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import lombok.Data;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;

@Data
public class QuestionDTO {
    private Long id;
    @NotBlank(message = "题目内容不能为空")
    private String content;
    @NotNull(message = "题型不能为空")
    private String type;
    private List<OptionDTO> options;
    private String answer;
    private List<KeyPointDTO> keyPoints;
    private Integer score;
    private Long categoryId;
    private String difficulty;
    private String analysis;
    private Integer status;

    @Data
    public static class OptionDTO {
        private String key;
        private String text;
    }

    @Data
    public static class KeyPointDTO {
        private String point;
        private Integer score;
    }
}
