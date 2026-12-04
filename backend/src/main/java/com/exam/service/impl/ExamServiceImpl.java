package com.exam.service.impl;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.exam.common.BusinessException;
import com.exam.common.ResultCode;
import com.exam.dto.ExamSubmitDTO;
import com.exam.dto.QuestionDTO;
import com.exam.dto.SaveAnswerDTO;
import com.exam.entity.*;
import com.exam.mapper.*;
import com.exam.security.UserContext;
import com.exam.service.ExamService;
import com.exam.util.AiGradingEngine;
import com.exam.vo.ExamResultVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ExamServiceImpl extends ServiceImpl<ExamRecordMapper, ExamRecord> implements ExamService {

    private final ExamPaperMapper paperMapper;
    private final PaperQuestionMapper paperQuestionMapper;
    private final QuestionMapper questionMapper;
    private final AnswerDetailMapper answerDetailMapper;
    private final RedisTemplate<String, Object> redisTemplate;
    private final AiGradingEngine aiGradingEngine;

    /**
     * 开始考试：防重复开考
     * 采用 Redis SETNX 分布式锁 + 数据库唯一索引双重保障
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long startExam(Long paperId) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) throw BusinessException.of(ResultCode.UNAUTHORIZED);
        Long userId = user.getUserId();

        ExamPaper paper = paperMapper.selectById(paperId);
        if (paper == null || (paper.getStatus() != null && paper.getStatus() == 0)) {
            throw BusinessException.of(ResultCode.EXAM_NOT_STARTED);
        }

        String examKey = userId + ":" + paperId;
        // 第一层：Redis 防重复（SETNX）
        String lockKey = "exam:lock:" + examKey;
        Boolean acquired = false;
        try {
            acquired = redisTemplate.opsForValue().setIfAbsent(lockKey, "1", 24, TimeUnit.HOURS);
        } catch (Exception e) {
            log.warn("Redis 不可用，跳过分布式锁: {}", e.getMessage());
            acquired = true; // Redis 不可用时依赖数据库唯一索引
        }
        if (Boolean.FALSE.equals(acquired)) {
            throw BusinessException.of(ResultCode.EXAM_DUPLICATE, "同一考生不可重复开考");
        }

        // 第二层：数据库查询已存在的进行中/已提交记录
        ExamRecord existing = this.getOne(new LambdaQueryWrapper<ExamRecord>()
                .eq(ExamRecord::getExamKey, examKey)
                .in(ExamRecord::getStatus, "IN_PROGRESS", "SUBMITTED", "GRADED"));
        if (existing != null) {
            throw BusinessException.of(ResultCode.EXAM_DUPLICATE, "同一考生不可重复开考");
        }

        ExamRecord record = new ExamRecord();
        record.setPaperId(paperId);
        record.setUserId(userId);
        record.setExamKey(examKey);
        record.setStartTime(LocalDateTime.now());
        record.setStatus("IN_PROGRESS");
        record.setObjectiveScore(0);
        record.setSubjectiveScore(0);
        record.setTotalScore(0);
        try {
            this.save(record);
        } catch (Exception e) {
            // 唯一索引冲突
            throw BusinessException.of(ResultCode.EXAM_DUPLICATE, "同一考生不可重复开考");
        }

        // 缓存考试截止时间
        try {
            redisTemplate.opsForValue().set("exam:deadline:" + record.getId(),
                    LocalDateTime.now().plusMinutes(paper.getDuration()).toString(),
                    paper.getDuration() + 10L, TimeUnit.MINUTES);
        } catch (Exception e) {
            log.warn("缓存考试截止时间失败: {}", e.getMessage());
        }

        return record.getId();
    }

    @Override
    public void saveAnswer(Long recordId, SaveAnswerDTO dto) {
        ExamRecord record = checkAndGetRecord(recordId);
        if (!"IN_PROGRESS".equals(record.getStatus())) {
            throw BusinessException.of(ResultCode.EXAM_SUBMITTED);
        }
        checkDeadline(record);
        // 答案暂存到 Redis，避免频繁写库
        try {
            String key = "exam:answers:" + recordId;
            redisTemplate.opsForHash().put(key, String.valueOf(dto.getQuestionId()), dto.getUserAnswer());
            redisTemplate.expire(key, 24, TimeUnit.HOURS);
        } catch (Exception e) {
            log.warn("暂存答案到 Redis 失败: {}", e.getMessage());
        }
    }

    /**
     * 交卷并自动判卷
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public ExamResultVO submit(ExamSubmitDTO dto) {
        ExamRecord record = checkAndGetRecord(dto.getRecordId());
        if (!"IN_PROGRESS".equals(record.getStatus())) {
            throw BusinessException.of(ResultCode.EXAM_SUBMITTED);
        }
        checkDeadline(record);

        ExamPaper paper = paperMapper.selectById(record.getPaperId());
        List<PaperQuestion> pqList = paperQuestionMapper.selectList(
                new LambdaQueryWrapper<PaperQuestion>().eq(PaperQuestion::getPaperId, paper.getId())
                        .orderByAsc(PaperQuestion::getSort));

        // 学生答案映射
        Map<Long, String> answerMap = dto.getAnswers() == null ? new HashMap<>() :
                dto.getAnswers().stream().collect(Collectors.toMap(
                        ExamSubmitDTO.AnswerDTO::getQuestionId,
                        a -> a.getUserAnswer() == null ? "" : a.getUserAnswer(),
                        (a, b) -> b));

        // 合并 Redis 暂存的答案
        try {
            Map<Object, Object> cached = redisTemplate.opsForHash().entries("exam:answers:" + record.getId());
            cached.forEach((k, v) -> answerMap.putIfAbsent(Long.valueOf(k.toString()), v.toString()));
        } catch (Exception e) {
            log.debug("无 Redis 暂存答案");
        }

        int objectiveScore = 0, subjectiveScore = 0, wrongCount = 0;
        List<ExamResultVO.AnswerResultVO> details = new ArrayList<>();

        for (PaperQuestion pq : pqList) {
            Question q = questionMapper.selectById(pq.getQuestionId());
            if (q == null) continue;
            String userAnswer = answerMap.getOrDefault(q.getId(), "");
            int gotScore = 0;
            boolean correct = false;
            String comment = "";
            String correctAnswer = q.getAnswer();

            if ("SHORT".equals(q.getType())) {
                // 主观题：规则引擎 AI 判分
                List<QuestionDTO.KeyPointDTO> keyPoints = StringUtils.hasText(q.getKeyPoints())
                        ? JSON.parseArray(q.getKeyPoints(), QuestionDTO.KeyPointDTO.class) : List.of();
                AiGradingEngine.GradeResult grade = aiGradingEngine.grade(userAnswer, keyPoints, pq.getScore());
                gotScore = grade.getScore();
                comment = grade.getComment();
                subjectiveScore += gotScore;
            } else {
                // 客观题：精确比对
                correct = aiGradingEngine.gradeObjective(userAnswer, q.getAnswer());
                gotScore = correct ? pq.getScore() : 0;
                objectiveScore += gotScore;
            }
            if (gotScore < pq.getScore()) wrongCount++;

            // 保存作答明细
            AnswerDetail detail = new AnswerDetail();
            detail.setRecordId(record.getId());
            detail.setQuestionId(q.getId());
            detail.setUserAnswer(userAnswer);
            detail.setCorrectAnswer(correctAnswer);
            detail.setScore(pq.getScore());
            detail.setGotScore(gotScore);
            detail.setCorrect(correct || gotScore >= pq.getScore());
            detail.setGradeComment(comment);
            answerDetailMapper.insert(detail);

            // 组装结果
            ExamResultVO.AnswerResultVO item = new ExamResultVO.AnswerResultVO();
            item.setQuestionId(q.getId());
            item.setContent(q.getContent());
            item.setUserAnswer(userAnswer);
            item.setCorrectAnswer(correctAnswer);
            item.setGotScore(gotScore);
            item.setFullScore(pq.getScore());
            item.setCorrect(correct || gotScore >= pq.getScore());
            item.setComment(comment);
            details.add(item);
        }

        int total = objectiveScore + subjectiveScore;
        record.setObjectiveScore(objectiveScore);
        record.setSubjectiveScore(subjectiveScore);
        record.setTotalScore(total);
        record.setWrongCount(wrongCount);
        record.setSubmitTime(LocalDateTime.now());
        record.setStatus("GRADED");
        this.updateById(record);

        // 清理 Redis 锁与临时数据
        try {
            redisTemplate.delete("exam:lock:" + record.getExamKey());
            redisTemplate.delete("exam:answers:" + record.getId());
            redisTemplate.delete("exam:deadline:" + record.getId());
        } catch (Exception e) {
            log.debug("清理 Redis 考试数据失败");
        }

        return buildResult(record, paper, details);
    }

    @Override
    public ExamResultVO result(Long recordId) {
        ExamRecord record = checkAndGetRecord(recordId);
        ExamPaper paper = paperMapper.selectById(record.getPaperId());
        List<AnswerDetail> details = answerDetailMapper.selectList(
                new LambdaQueryWrapper<AnswerDetail>().eq(AnswerDetail::getRecordId, recordId));
        List<ExamResultVO.AnswerResultVO> items = details.stream().map(d -> {
            ExamResultVO.AnswerResultVO item = new ExamResultVO.AnswerResultVO();
            Question q = questionMapper.selectById(d.getQuestionId());
            item.setQuestionId(d.getQuestionId());
            item.setContent(q != null ? q.getContent() : "");
            item.setUserAnswer(d.getUserAnswer());
            item.setCorrectAnswer(d.getCorrectAnswer());
            item.setGotScore(d.getGotScore());
            item.setFullScore(d.getScore());
            item.setCorrect(d.getCorrect());
            item.setComment(d.getGradeComment());
            return item;
        }).collect(Collectors.toList());
        return buildResult(record, paper, items);
    }

    @Override
    public List<ExamRecord> myRecords() {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) throw BusinessException.of(ResultCode.UNAUTHORIZED);
        return this.list(new LambdaQueryWrapper<ExamRecord>()
                .eq(ExamRecord::getUserId, user.getUserId())
                .orderByDesc(ExamRecord::getStartTime));
    }

    /** 定时处理超时未交卷：每秒扫描，超时自动判卷为 0 或按已暂存答案判分 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int handleOverdue() {
        List<ExamRecord> inProgress = this.list(new LambdaQueryWrapper<ExamRecord>()
                .eq(ExamRecord::getStatus, "IN_PROGRESS"));
        int count = 0;
        for (ExamRecord record : inProgress) {
            ExamPaper paper = paperMapper.selectById(record.getPaperId());
            if (paper == null) continue;
            LocalDateTime deadline = record.getStartTime().plusMinutes(paper.getDuration());
            if (LocalDateTime.now().isAfter(deadline)) {
                record.setStatus("OVERDUE");
                record.setSubmitTime(LocalDateTime.now());
                record.setTotalScore(0);
                this.updateById(record);
                count++;
                log.info("考试超时自动处理: recordId={}", record.getId());
            }
        }
        return count;
    }

    private ExamRecord checkAndGetRecord(Long recordId) {
        ExamRecord record = this.getById(recordId);
        if (record == null) throw BusinessException.of(ResultCode.EXAM_NOT_FOUND);
        UserContext.LoginUser user = UserContext.get();
        // 学生只能访问自己的考试记录；管理员/教师可访问全部
        if (user != null && "STUDENT".equals(user.getRole()) && !record.getUserId().equals(user.getUserId())) {
            throw BusinessException.of(ResultCode.FORBIDDEN);
        }
        return record;
    }

    private void checkDeadline(ExamRecord record) {
        ExamPaper paper = paperMapper.selectById(record.getPaperId());
        if (paper == null) return;
        LocalDateTime deadline = record.getStartTime().plusMinutes(paper.getDuration());
        if (LocalDateTime.now().isAfter(deadline)) {
            throw BusinessException.of(ResultCode.EXAM_ENDED, "考试时间已结束");
        }
    }

    private ExamResultVO buildResult(ExamRecord record, ExamPaper paper, List<ExamResultVO.AnswerResultVO> details) {
        ExamResultVO vo = new ExamResultVO();
        vo.setRecordId(record.getId());
        vo.setPaperId(record.getPaperId());
        vo.setPaperName(paper != null ? paper.getName() : "");
        vo.setObjectiveScore(record.getObjectiveScore());
        vo.setSubjectiveScore(record.getSubjectiveScore());
        vo.setTotalScore(record.getTotalScore());
        vo.setFullScore(paper != null ? paper.getTotalScore() : 0);
        vo.setWrongCount(record.getWrongCount());
        vo.setSubmitTime(record.getSubmitTime());
        vo.setDetails(details);
        return vo;
    }
}
