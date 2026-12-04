package com.exam.service.impl;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.exam.common.BusinessException;
import com.exam.common.ResultCode;
import com.exam.dto.PaperCreateDTO;
import com.exam.dto.QuestionDTO;
import com.exam.entity.ExamPaper;
import com.exam.entity.PaperQuestion;
import com.exam.entity.Question;
import com.exam.mapper.ExamPaperMapper;
import com.exam.mapper.PaperQuestionMapper;
import com.exam.mapper.QuestionMapper;
import com.exam.security.UserContext;
import com.exam.service.ExamPaperService;
import com.exam.service.QuestionService;
import com.exam.vo.ExamPaperVO;
import com.exam.vo.QuestionVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ExamPaperServiceImpl extends ServiceImpl<ExamPaperMapper, ExamPaper> implements ExamPaperService {

    private final PaperQuestionMapper paperQuestionMapper;
    private final QuestionMapper questionMapper;
    private final QuestionService questionService;

    @Override
    public IPage<ExamPaperVO> page(Integer current, Integer size, String keyword) {
        Page<ExamPaper> page = new Page<>(current == null ? 1 : current, size == null ? 10 : size);
        LambdaQueryWrapper<ExamPaper> w = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) w.like(ExamPaper::getName, keyword);
        w.eq(ExamPaper::getDeleted, 0).orderByDesc(ExamPaper::getCreateTime);
        return this.page(page, w).convert(this::toVO);
    }

    @Override
    public ExamPaperVO detail(Long id) {
        ExamPaper paper = this.getById(id);
        if (paper == null) throw BusinessException.of(ResultCode.PAPER_NOT_FOUND);
        ExamPaperVO vo = toVO(paper);
        List<PaperQuestion> pqList = paperQuestionMapper.selectList(
                new LambdaQueryWrapper<PaperQuestion>().eq(PaperQuestion::getPaperId, id)
                        .orderByAsc(PaperQuestion::getSort));
        List<QuestionVO> questions = pqList.stream().map(pq -> {
            Question q = questionMapper.selectById(pq.getQuestionId());
            if (q == null) return null;
            QuestionVO qvo = new QuestionVO();
            BeanUtils.copyProperties(q, qvo, "options");
            if (StringUtils.hasText(q.getOptions())) {
                qvo.setOptions(JSON.parseArray(q.getOptions(), QuestionDTO.OptionDTO.class));
            }
            return qvo;
        }).filter(Objects::nonNull).collect(Collectors.toList());
        vo.setQuestions(questions);
        return vo;
    }

    /**
     * 组卷：手工组卷直接保存；随机组卷按比例抽题，保证抽题不重复、总分与设置一致
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(PaperCreateDTO dto) {
        List<PaperQuestion> selected = new ArrayList<>();
        Set<Long> usedIds = new HashSet<>();

        if ("RANDOM".equalsIgnoreCase(dto.getCreateType())) {
            // 按比例随机组卷：逐条规则抽题，排除已选题目
            for (PaperCreateDTO.RandomRuleDTO rule : dto.getRules()) {
                if (rule.getCount() == null || rule.getCount() <= 0) continue;
                List<Question> drawn = questionService.drawQuestions(
                        rule.getCategoryId(), rule.getType(), rule.getCount(), usedIds);
                if (drawn.size() < rule.getCount()) {
                    throw BusinessException.of(ResultCode.CONFLICT,
                            "题库中符合条件的题目不足，无法抽取 " + rule.getCount() + " 道题");
                }
                for (Question q : drawn) {
                    if (!usedIds.add(q.getId())) continue; // 去重保护
                    PaperQuestion pq = new PaperQuestion();
                    pq.setQuestionId(q.getId());
                    pq.setScore(rule.getScore() != null ? rule.getScore() : q.getScore());
                    selected.add(pq);
                }
            }
        } else {
            // 手工组卷
            if (dto.getQuestions() == null || dto.getQuestions().isEmpty()) {
                throw BusinessException.of(ResultCode.BAD_REQUEST, "手工组卷必须选择题目");
            }
            int sort = 0;
            for (PaperCreateDTO.PaperQuestionDTO item : dto.getQuestions()) {
                if (!usedIds.add(item.getQuestionId())) {
                    throw BusinessException.of(ResultCode.CONFLICT, "试卷中不能包含重复题目");
                }
                Question q = questionMapper.selectById(item.getQuestionId());
                if (q == null) throw BusinessException.of(ResultCode.QUESTION_NOT_FOUND);
                PaperQuestion pq = new PaperQuestion();
                pq.setQuestionId(item.getQuestionId());
                pq.setScore(item.getScore() != null ? item.getScore() : q.getScore());
                pq.setSort(sort++);
                selected.add(pq);
            }
        }

        if (selected.isEmpty()) {
            throw BusinessException.of(ResultCode.BAD_REQUEST, "试卷不能为空");
        }

        // 计算总分并校验
        int totalScore = selected.stream().mapToInt(PaperQuestion::getScore).sum();
        if (dto.getDuration() != null && dto.getDuration() <= 0) {
            throw BusinessException.of(ResultCode.BAD_REQUEST, "考试时长必须大于 0");
        }

        ExamPaper paper = new ExamPaper();
        paper.setName(dto.getName());
        paper.setCreateType(dto.getCreateType() == null ? "MANUAL" : dto.getCreateType());
        paper.setDuration(dto.getDuration() == null ? 60 : dto.getDuration());
        paper.setTotalScore(totalScore);
        paper.setStatus(1);
        UserContext.LoginUser user = UserContext.get();
        paper.setCreatorId(user != null ? user.getUserId() : 0L);
        this.save(paper);

        int sort = 0;
        for (PaperQuestion pq : selected) {
            pq.setPaperId(paper.getId());
            pq.setSort(sort++);
            paperQuestionMapper.insert(pq);
        }
        return paper.getId();
    }

    @Override
    public void updateStatus(Long id, Integer status) {
        ExamPaper paper = this.getById(id);
        if (paper == null) throw BusinessException.of(ResultCode.PAPER_NOT_FOUND);
        paper.setStatus(status);
        this.updateById(paper);
    }

    @Override
    public void delete(Long id) {
        this.removeById(id);
        paperQuestionMapper.delete(new LambdaQueryWrapper<PaperQuestion>().eq(PaperQuestion::getPaperId, id));
    }

    @Override
    public List<QuestionVO> questionsForExam(Long paperId) {
        ExamPaper paper = this.getById(paperId);
        if (paper == null || (paper.getStatus() != null && paper.getStatus() == 0)) {
            throw BusinessException.of(ResultCode.EXAM_NOT_STARTED, "试卷不存在或未发布");
        }
        List<PaperQuestion> pqList = paperQuestionMapper.selectList(
                new LambdaQueryWrapper<PaperQuestion>().eq(PaperQuestion::getPaperId, paperId)
                        .orderByAsc(PaperQuestion::getSort));
        return pqList.stream().map(pq -> {
            Question q = questionMapper.selectById(pq.getQuestionId());
            if (q == null) return null;
            QuestionVO vo = new QuestionVO();
            vo.setId(q.getId());
            vo.setType(q.getType());
            vo.setContent(q.getContent());
            vo.setScore(pq.getScore());
            // 考试时隐藏标准答案和解析
            if (StringUtils.hasText(q.getOptions())) {
                vo.setOptions(JSON.parseArray(q.getOptions(), QuestionDTO.OptionDTO.class));
            }
            return vo;
        }).filter(Objects::nonNull).collect(Collectors.toList());
    }

    private ExamPaperVO toVO(ExamPaper paper) {
        ExamPaperVO vo = new ExamPaperVO();
        BeanUtils.copyProperties(paper, vo);
        return vo;
    }
}
