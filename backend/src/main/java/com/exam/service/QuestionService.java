package com.exam.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.exam.dto.QuestionDTO;
import com.exam.dto.QuestionImportDTO;
import com.exam.dto.QuestionQueryDTO;
import com.exam.entity.Question;
import com.exam.vo.QuestionVO;

import java.util.List;
import java.util.Set;

public interface QuestionService extends IService<Question> {
    IPage<QuestionVO> page(QuestionQueryDTO query);
    QuestionVO detail(Long id);
    Long create(QuestionDTO dto);
    void update(QuestionDTO dto);
    void delete(Long id);
    /** 批量导入题目，返回成功条数 */
    int batchImport(List<QuestionImportDTO> rows);
    /** 按条件抽取不重复题目（随机组卷用） */
    List<Question> drawQuestions(Long categoryId, String type, int count, Set<Long> excludeIds);
    void createCategory(String name, String description, Long parentId);
    List<com.exam.entity.QuestionCategory> listCategories();
}
