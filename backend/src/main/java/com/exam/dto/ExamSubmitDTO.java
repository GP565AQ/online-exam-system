package com.exam.dto;

import lombok.Data;
import jakarta.validation.constraints.NotNull;
import java.util.List;

@Data
public class ExamSubmitDTO {
    @NotNull(message = "记录ID不能为空")
    private Long recordId;
    private List<AnswerDTO> answers;

    @Data
    public static class AnswerDTO {
        private Long questionId;
        private String userAnswer;
    }
}
