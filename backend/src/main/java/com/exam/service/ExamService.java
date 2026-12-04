package com.exam.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.exam.dto.ExamSubmitDTO;
import com.exam.dto.SaveAnswerDTO;
import com.exam.entity.ExamRecord;
import com.exam.vo.ExamResultVO;

import java.util.List;
import java.util.Map;

public interface ExamService extends IService<ExamRecord> {
    /** 学生默认答题次数（用户未单独设置时） */
    int DEFAULT_ATTEMPTS = 3;

    /** 开始考试（每人每卷最多 3 次） */
    Long startExam(Long paperId);
    /** 查询当前用户在某试卷上的答题机会 */
    Map<String, Integer> getAttempts(Long paperId);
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
