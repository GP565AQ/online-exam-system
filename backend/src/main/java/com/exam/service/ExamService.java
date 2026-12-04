package com.exam.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.exam.dto.ExamSubmitDTO;
import com.exam.dto.SaveAnswerDTO;
import com.exam.entity.ExamRecord;
import com.exam.vo.ExamResultVO;

import java.util.List;

public interface ExamService extends IService<ExamRecord> {
    /** 开始考试（防重复开考） */
    Long startExam(Long paperId);
    /** 暂存答案 */
    void saveAnswer(Long recordId, SaveAnswerDTO dto);
    /** 交卷并自动判卷 */
    ExamResultVO submit(ExamSubmitDTO dto);
    /** 查询考试结果 */
    ExamResultVO result(Long recordId);
    /** 我的考试记录 */
    List<ExamRecord> myRecords();
    /** 定时处理超时未交卷 */
    int handleOverdue();
}
