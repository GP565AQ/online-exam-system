package com.exam.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 题目
 */
@Data
@TableName("question")
public class Question {
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 题型: SINGLE/MULTI/JUDGE/SHORT */
    private String type;
    private String content;
    /** JSON 数组: [{key:"A",text:"..."}] */
    private String options;
    /** 标准答案: 客观题为选项key，主观题为参考答案 */
    private String answer;
    /** 主观题判分要点 JSON 数组 */
    private String keyPoints;
    private Integer score;
    private Long categoryId;
    private String difficulty;
    private String analysis;
    private Integer status;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
    @TableLogic
    private Integer deleted;
}
