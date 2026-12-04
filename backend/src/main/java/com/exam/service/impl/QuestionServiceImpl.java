package com.exam.service.impl;

import com.alibaba.excel.EasyExcel;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.alibaba.fastjson2.JSON;
import com.exam.common.BusinessException;
import com.exam.common.PageResult;
import com.exam.common.ResultCode;
import com.exam.dto.QuestionDTO;
import com.exam.dto.QuestionImportDTO;
import com.exam.dto.QuestionQueryDTO;
import com.exam.entity.Question;
import com.exam.entity.QuestionCategory;
import com.exam.mapper.QuestionCategoryMapper;
import com.exam.mapper.QuestionMapper;
import com.exam.service.QuestionService;
import com.exam.vo.QuestionVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.io.ByteArrayInputStream;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class QuestionServiceImpl extends ServiceImpl<QuestionMapper, Question> implements QuestionService {

    private final QuestionCategoryMapper categoryMapper;
    private final RedisTemplate<String, Object> redisTemplate;

    @Override
    public IPage<QuestionVO> page(QuestionQueryDTO query) {
        Page<Question> page = new Page<>(query.getCurrent(), query.getSize());
        LambdaQueryWrapper<Question> w = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(query.getType())) w.eq(Question::getType, query.getType());
        if (query.getCategoryId() != null) w.eq(Question::getCategoryId, query.getCategoryId());
        if (StringUtils.hasText(query.getDifficulty())) w.eq(Question::getDifficulty, query.getDifficulty());
        if (StringUtils.hasText(query.getKeyword())) w.like(Question::getContent, query.getKeyword());
        w.eq(Question::getDeleted, 0).orderByDesc(Question::getCreateTime);
        IPage<Question> result = this.page(page, w);
        return result.convert(this::toVO);
    }

    @Override
    public QuestionVO detail(Long id) {
        Question q = this.getById(id);
        if (q == null) throw BusinessException.of(ResultCode.QUESTION_NOT_FOUND);
        return toVO(q);
    }

    @Override
    public Long create(QuestionDTO dto) {
        Question q = new Question();
        fillFromDTO(q, dto);
        this.save(q);
        clearCache();
        return q.getId();
    }

    @Override
    public void update(QuestionDTO dto) {
        Question q = this.getById(dto.getId());
        if (q == null) throw BusinessException.of(ResultCode.QUESTION_NOT_FOUND);
        fillFromDTO(q, dto);
        this.updateById(q);
        clearCache();
    }

    @Override
    public void delete(Long id) {
        this.removeById(id);
        clearCache();
    }

    private void fillFromDTO(Question q, QuestionDTO dto) {
        q.setType(dto.getType());
        q.setContent(dto.getContent());
        q.setAnswer(dto.getAnswer());
        q.setScore(dto.getScore());
        q.setCategoryId(dto.getCategoryId());
        q.setDifficulty(dto.getDifficulty());
        q.setAnalysis(dto.getAnalysis());
        q.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        if (dto.getOptions() != null) q.setOptions(JSON.toJSONString(dto.getOptions()));
        if (dto.getKeyPoints() != null) q.setKeyPoints(JSON.toJSONString(dto.getKeyPoints()));
    }

    /**
     * 批量导入题目：使用 MyBatis-Plus 批量插入，1000 条目标 ≤30 秒
     * 优化：分批处理 + 分类缓存映射
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int batchImport(List<QuestionImportDTO> rows) {
        if (rows == null || rows.isEmpty()) return 0;
        long start = System.currentTimeMillis();

        // 分类名 -> ID 缓存
        Map<String, Long> categoryCache = new HashMap<>();
        categoryMapper.selectList(null).forEach(c -> categoryCache.put(c.getName(), c.getId()));

        List<Question> questions = new ArrayList<>(rows.size());
        for (QuestionImportDTO row : rows) {
            if (!StringUtils.hasText(row.getContent())) continue;
            Question q = new Question();
            String type = mapType(row.getType());
            q.setType(type);
            q.setContent(row.getContent());
            // 组装选项
            List<QuestionDTO.OptionDTO> options = new ArrayList<>();
            addOption(options, "A", row.getOptionA());
            addOption(options, "B", row.getOptionB());
            addOption(options, "C", row.getOptionC());
            addOption(options, "D", row.getOptionD());
            q.setOptions(JSON.toJSONString(options));
            q.setAnswer(row.getAnswer());
            q.setScore(row.getScore() == null ? 5 : row.getScore());
            q.setDifficulty(StringUtils.hasText(row.getDifficulty()) ? row.getDifficulty() : "MEDIUM");
            q.setStatus(1);
            String catName = StringUtils.hasText(row.getCategoryName()) ? row.getCategoryName() : "默认分类";
            q.setCategoryId(categoryCache.computeIfAbsent(catName, name -> {
                QuestionCategory c = new QuestionCategory();
                c.setName(name);
                categoryMapper.insert(c);
                return c.getId();
            }));
            questions.add(q);
        }

        // 分批插入，每批 500
        final int batchSize = 500;
        for (int i = 0; i < questions.size(); i += batchSize) {
            List<Question> batch = questions.subList(i, Math.min(i + batchSize, questions.size()));
            insertBatch(batch);
        }
        clearCache();
        long cost = System.currentTimeMillis() - start;
        log.info("批量导入 {} 条题目，耗时 {} ms", questions.size(), cost);
        return questions.size();
    }

    /** 使用 MyBatis-Plus saveBatch 的底层分批能力 */
    private void insertBatch(List<Question> batch) {
        this.saveBatch(batch, 500);
    }

    private void addOption(List<QuestionDTO.OptionDTO> opts, String key, String text) {
        if (StringUtils.hasText(text)) {
            QuestionDTO.OptionDTO o = new QuestionDTO.OptionDTO();
            o.setKey(key);
            o.setText(text);
            opts.add(o);
        }
    }

    private String mapType(String raw) {
        if (raw == null) return "SINGLE";
        return switch (raw.toUpperCase()) {
            case "多选", "MULTI" -> "MULTI";
            case "判断", "JUDGE" -> "JUDGE";
            case "简答", "主观", "SHORT" -> "SHORT";
            default -> "SINGLE";
        };
    }

    /**
     * 按条件抽题，保证不重复：排除已选题目 ID，SQL 层用 ORDER BY RAND() 随机
     */
    @Override
    public List<Question> drawQuestions(Long categoryId, String type, int count, Set<Long> excludeIds) {
        LambdaQueryWrapper<Question> w = new LambdaQueryWrapper<>();
        w.eq(Question::getStatus, 1).eq(Question::getDeleted, 0);
        if (categoryId != null) w.eq(Question::getCategoryId, categoryId);
        if (StringUtils.hasText(type)) w.eq(Question::getType, type);
        if (excludeIds != null && !excludeIds.isEmpty()) w.notIn(Question::getId, excludeIds);
        w.last("ORDER BY RAND() LIMIT " + count);
        return this.list(w);
    }

    @Override
    public void createCategory(String name, String description, Long parentId) {
        QuestionCategory c = new QuestionCategory();
        c.setName(name);
        c.setDescription(description);
        c.setParentId(parentId);
        categoryMapper.insert(c);
    }

    @Override
    public List<QuestionCategory> listCategories() {
        return categoryMapper.selectList(new LambdaQueryWrapper<QuestionCategory>()
                .eq(QuestionCategory::getDeleted, 0).orderByAsc(QuestionCategory::getSort));
    }

    private QuestionVO toVO(Question q) {
        QuestionVO vo = new QuestionVO();
        BeanUtils.copyProperties(q, vo, "options");
        if (StringUtils.hasText(q.getOptions())) {
            vo.setOptions(JSON.parseArray(q.getOptions(), QuestionDTO.OptionDTO.class));
        }
        if (q.getCategoryId() != null) {
            QuestionCategory c = categoryMapper.selectById(q.getCategoryId());
            if (c != null) vo.setCategoryName(c.getName());
        }
        return vo;
    }

    private void clearCache() {
        try {
            redisTemplate.delete("exam:questions:*");
        } catch (Exception e) {
            log.warn("清理题目缓存失败（Redis 可能未启动）: {}", e.getMessage());
        }
    }
}
