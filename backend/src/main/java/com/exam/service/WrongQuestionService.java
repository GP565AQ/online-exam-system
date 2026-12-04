package com.exam.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.exam.vo.WrongQuestionVO;
import java.util.Map;

public interface WrongQuestionService {
    IPage<WrongQuestionVO> page(Integer current, Integer size, Long studentId, Long paperId,
                                Long questionId, String keyword);
    Map<String, Long> summary(Long studentId);
}
