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
    /** 用于防重复开考的业务唯一键: userId + paperId 唯一索引 */
    private String examKey;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
