package com.exam.vo;

import lombok.Data;
import java.time.LocalDateTime;

/** 错题本条目：一次考试中的一道错题 */
@Data
public class WrongQuestionVO {
    private Long id;
    private Long recordId;
    private Long questionId;
    private Long studentId;
    private String studentName;
    private String username;
    private String className;
    private Long paperId;
    private String paperName;
    private Integer attemptNo;
    private String type;
    private String difficulty;
    private String content;
    private String options;
    private String userAnswer;
    private String standardAnswer;
    private String analysis;
    private String gradeComment;
    private Integer gotScore;
    private Integer fullScore;
    private LocalDateTime submitTime;
}
