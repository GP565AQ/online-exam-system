package com.exam.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.exam.common.BusinessException;
import com.exam.common.ResultCode;
import com.exam.mapper.WrongQuestionMapper;
import com.exam.security.UserContext;
import com.exam.service.WrongQuestionService;
import com.exam.vo.WrongQuestionVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class WrongQuestionServiceImpl implements WrongQuestionService {

    private final WrongQuestionMapper wrongQuestionMapper;

    @Override
    public IPage<WrongQuestionVO> page(Integer current, Integer size, Long studentId, Long paperId,
                                        Long questionId, String keyword) {
        Long effectiveStudentId = resolveStudentId(studentId);
        int safeCurrent = current == null || current < 1 ? 1 : current;
        int safeSize = size == null || size < 1 ? 10 : Math.min(size, 100);
        Page<WrongQuestionVO> page = new Page<>(safeCurrent, safeSize);
        return wrongQuestionMapper.pageWrong(page, effectiveStudentId, paperId, questionId,
                StringUtils.hasText(keyword) ? keyword.trim() : null);
    }

    @Override
    public Map<String, Long> summary(Long studentId) {
        Long effectiveStudentId = resolveStudentId(studentId);
        Map<String, Long> counts = wrongQuestionMapper.countSummary(effectiveStudentId);
        Map<String, Long> result = new LinkedHashMap<>();
        result.put("total", counts == null ? 0L : counts.getOrDefault("total", 0L));
        result.put("questionCount", counts == null ? 0L : counts.getOrDefault("questionCount", 0L));
        result.put("studentCount", counts == null ? 0L : counts.getOrDefault("studentCount", 0L));
        return result;
    }

    /** 学生强制只能查询本人；管理员和老师可指定学生或查看全部学生 */
    private Long resolveStudentId(Long studentId) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) throw BusinessException.of(ResultCode.UNAUTHORIZED);
        if ("STUDENT".equals(user.getRole())) {
            if (studentId != null && !studentId.equals(user.getUserId())) {
                throw BusinessException.of(ResultCode.FORBIDDEN);
            }
            return user.getUserId();
        }
        return studentId;
    }
}
