package com.exam.dto;

import lombok.Data;

@Data
public class QuestionQueryDTO {
    private Integer current = 1;
    private Integer size = 10;
    private String type;
    private Long categoryId;
    private String difficulty;
    private String keyword;
}
