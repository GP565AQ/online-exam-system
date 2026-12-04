package com.exam;

import com.exam.dto.QuestionDTO;
import com.exam.util.AiGradingEngine;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * AI 判卷引擎单元测试 —— 覆盖边界分数判定
 */
class AiGradingEngineTest {

    private AiGradingEngine engine;
    private List<QuestionDTO.KeyPointDTO> keyPoints;

    @BeforeEach
    void setUp() {
        engine = new AiGradingEngine();
        keyPoints = new ArrayList<>();
        keyPoints.add(kp("缓存", 4));
        keyPoints.add(kp("会话", 3));
        keyPoints.add(kp("热点数据", 3));
    }

    private QuestionDTO.KeyPointDTO kp(String point, int score) {
        QuestionDTO.KeyPointDTO kp = new QuestionDTO.KeyPointDTO();
        kp.setPoint(point);
        kp.setScore(score);
        return kp;
    }

    @Test
    @DisplayName("空答案应得 0 分")
    void testEmptyAnswer() {
        AiGradingEngine.GradeResult r = engine.grade("", keyPoints, 10);
        assertEquals(0, r.getScore());
        assertEquals(0.0, r.getCoverage());
    }

    @Test
    @DisplayName("null 答案应得 0 分")
    void testNullAnswer() {
        AiGradingEngine.GradeResult r = engine.grade(null, keyPoints, 10);
        assertEquals(0, r.getScore());
    }

    @Test
    @DisplayName("未配置判分要点应得 0 分并有说明")
    void testNoKeyPoints() {
        AiGradingEngine.GradeResult r = engine.grade("缓存会话热点数据", List.of(), 10);
        assertEquals(0, r.getScore());
        assertTrue(r.getComment().contains("未配置"));
    }

    @Test
    @DisplayName("命中全部要点且文本相似度高应得满分")
    void testFullScore() {
        String answer = "Redis 在项目中的作用：缓存热点数据，加速访问；会话 session 共享；存储热点数据。缓存、会话、热点数据三者都用到了。";
        AiGradingEngine.GradeResult r = engine.grade(answer, keyPoints, 10);
        assertEquals(10, r.getScore(), "全部要点命中应得满分");
        assertEquals(1.0, r.getCoverage());
    }

    @Test
    @DisplayName("命中部分要点时分数应在 (0, maxScore) 之间")
    void testPartialScore() {
        String answer = "Redis 主要用于缓存，提高系统性能。缓存很重要。";
        AiGradingEngine.GradeResult r = engine.grade(answer, keyPoints, 10);
        assertTrue(r.getScore() > 0 && r.getScore() < 10,
                "部分命中分数应在 0 和满分之间，实际: " + r.getScore());
    }

    @Test
    @DisplayName("分数严格不超过满分（上边界）")
    void testUpperBoundary() {
        String answer = "缓存 会话 热点数据 缓存 会话 热点数据 Redis 缓存会话热点数据";
        AiGradingEngine.GradeResult r = engine.grade(answer, keyPoints, 10);
        assertTrue(r.getScore() <= 10, "得分不能超过满分");
    }

    @Test
    @DisplayName("分数严格不小于 0（下边界）")
    void testLowerBoundary() {
        String answer = "完全不相关的答案 abcdefg";
        AiGradingEngine.GradeResult r = engine.grade(answer, keyPoints, 10);
        assertTrue(r.getScore() >= 0, "得分不能小于 0");
    }

    @Test
    @DisplayName("同义词匹配：使用'电脑'应命中'计算机'要点")
    void testSynonymMatch() {
        List<QuestionDTO.KeyPointDTO> kps = List.of(kp("计算机", 10));
        AiGradingEngine.GradeResult r = engine.grade("这道题讲的是电脑的组成", kps, 10);
        assertEquals(1.0, r.getCoverage(), "同义词'电脑'应命中'计算机'");
    }

    @Test
    @DisplayName("客观题单选判分")
    void testObjectiveSingle() {
        assertTrue(engine.gradeObjective("B", "B"));
        assertFalse(engine.gradeObjective("A", "B"));
    }

    @Test
    @DisplayName("客观题多选忽略顺序与空格")
    void testObjectiveMulti() {
        assertTrue(engine.gradeObjective("A,C", "C, A"));
        assertTrue(engine.gradeObjective("AC", "CA"));
        assertFalse(engine.gradeObjective("AB", "AC"));
    }

    @Test
    @DisplayName("客观题 null 答案判错")
    void testObjectiveNull() {
        assertFalse(engine.gradeObjective(null, "A"));
        assertFalse(engine.gradeObjective("A", null));
    }

    @Test
    @DisplayName("判分结果可复现（确定性）")
    void testDeterministic() {
        String answer = "缓存热点数据和会话管理";
        AiGradingEngine.GradeResult r1 = engine.grade(answer, keyPoints, 10);
        AiGradingEngine.GradeResult r2 = engine.grade(answer, keyPoints, 10);
        assertEquals(r1.getScore(), r2.getScore());
        assertEquals(r1.getCoverage(), r2.getCoverage());
    }
}
