package com.exam.vo;

import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class ExamPaperVO {
    private Long id;
    private String name;
    private Integer totalScore;
    private Integer duration;
    private String createType;
    private Integer status;
    private List<QuestionVO> questions;
    private LocalDateTime createTime;
}
