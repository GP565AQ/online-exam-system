package com.exam.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 考试记录（一次开考一条）
 */
@Data
@TableName("exam_record")
public class ExamRecord {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long paperId;
    private Long userId;
    private LocalDateTime startTime;
    private LocalDateTime submitTime;
    /** 状态: IN_PROGRESS/SUBMITTED/GRADED/OVERDUE */
    private String status;
    private Integer objectiveScore;
    private Integer subjectiveScore;
    private Integer totalScore;
    private Integer wrongCount;
    /** 用于标识第几次作答（每套试卷每人最多 3 次） */
    private Integer attemptNo;
    /** 业务唯一键: userId + paperId + attemptNo */
    private String examKey;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
