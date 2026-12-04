package com.exam.entity;

import com.baomidou.mybatisplus.annotation.*;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 作答明细
 */
@Data
@TableName("answer_detail")
public class AnswerDetail {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long recordId;
    private Long questionId;
    /** 考生答案 */
    private String userAnswer;
    private String correctAnswer;
    private Integer score;
    private Integer gotScore;
    private Boolean correct;
    /** 主观题 AI 判分说明 */
    private String gradeComment;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
