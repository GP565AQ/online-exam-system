package com.exam.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.exam.dto.PaperCreateDTO;
import com.exam.entity.ExamPaper;
import com.exam.vo.ExamPaperVO;
import com.exam.vo.QuestionVO;

import java.util.List;

public interface ExamPaperService extends IService<ExamPaper> {
    IPage<ExamPaperVO> page(Integer current, Integer size, String keyword);
    ExamPaperVO detail(Long id);
    /** 手工组卷 / 按比例随机组卷 */
    Long create(PaperCreateDTO dto);
    void updateStatus(Long id, Integer status);
    void delete(Long id);
    /** 获取试卷题目（考试时用，不含答案） */
    List<QuestionVO> questionsForExam(Long paperId);
}
