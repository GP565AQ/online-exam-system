package com.exam.vo;

import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class ExamResultVO {
    private Long recordId;
    private Long paperId;
    private String paperName;
    private Integer objectiveScore;
    private Integer subjectiveScore;
    private Integer totalScore;
    private Integer fullScore;
    private Integer wrongCount;
    private LocalDateTime submitTime;
    private List<AnswerResultVO> details;

    @Data
    public static class AnswerResultVO {
        private Long questionId;
        private String content;
        private String userAnswer;
        private String correctAnswer;
        private Integer gotScore;
        private Integer fullScore;
        private Boolean correct;
        private String comment;
    }
}
