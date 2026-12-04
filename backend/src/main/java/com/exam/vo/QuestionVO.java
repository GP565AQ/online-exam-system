package com.exam.vo;

import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;
import com.exam.dto.QuestionDTO;

@Data
public class QuestionVO {
    private Long id;
    private String type;
    private String content;
    private List<QuestionDTO.OptionDTO> options;
    private String answer;
    private String analysis;
    private Integer score;
    private Long categoryId;
    private String categoryName;
    private String difficulty;
    private LocalDateTime createTime;
}
