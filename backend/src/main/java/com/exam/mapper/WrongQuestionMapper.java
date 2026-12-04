package com.exam.mapper;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.exam.vo.WrongQuestionVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.Map;

@Mapper
public interface WrongQuestionMapper {

    /** 已判卷考试中未得满分的题目（含答错、部分得分和未作答） */
    @Select("""
            <script>
            SELECT d.id, d.record_id, d.question_id,
                   u.id AS student_id, u.real_name AS student_name, u.username, u.class_name,
                   p.id AS paper_id, p.name AS paper_name, e.attempt_no,
                   q.type, q.difficulty, q.content, q.options, d.user_answer,
                   d.correct_answer AS standard_answer, q.analysis, d.grade_comment,
                   d.got_score, d.score AS full_score, e.submit_time
            FROM answer_detail d
            JOIN exam_record e ON e.id = d.record_id
            JOIN sys_user u ON u.id = e.user_id AND u.deleted = 0
            JOIN exam_paper p ON p.id = e.paper_id AND p.deleted = 0
            JOIN question q ON q.id = d.question_id AND q.deleted = 0
            WHERE e.status = 'GRADED'
              AND (d.got_score &lt; d.score OR d.correct = 0 OR d.correct IS NULL)
              <if test="studentId != null">AND u.id = #{studentId}</if>
              <if test="paperId != null">AND p.id = #{paperId}</if>
              <if test="questionId != null">AND q.id = #{questionId}</if>
              <if test="keyword != null and keyword != ''">AND q.content LIKE CONCAT('%', #{keyword}, '%')</if>
            ORDER BY e.submit_time DESC, d.id DESC
            </script>
            """)
    IPage<WrongQuestionVO> pageWrong(IPage<WrongQuestionVO> page,
                                     @Param("studentId") Long studentId,
                                     @Param("paperId") Long paperId,
                                     @Param("questionId") Long questionId,
                                     @Param("keyword") String keyword);

    @Select("""
            <script>
            SELECT COUNT(*) AS total,
                   COUNT(DISTINCT d.question_id) AS questionCount,
                   COUNT(DISTINCT e.user_id) AS studentCount
            FROM answer_detail d
            JOIN exam_record e ON e.id = d.record_id
            JOIN sys_user u ON u.id = e.user_id AND u.deleted = 0
            JOIN exam_paper p ON p.id = e.paper_id AND p.deleted = 0
            JOIN question q ON q.id = d.question_id AND q.deleted = 0
            WHERE e.status = 'GRADED'
              AND (d.got_score &lt; d.score OR d.correct = 0 OR d.correct IS NULL)
              <if test="studentId != null">AND u.id = #{studentId}</if>
            </script>
            """)
    Map<String, Long> countSummary(@Param("studentId") Long studentId);
}
