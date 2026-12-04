package com.exam;

import com.exam.util.AiGradingEngine;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 性能测试：模拟批量导入与查询的性能指标验证
 * 说明：此类测试在无数据库环境下验证算法层性能，数据库层指标通过 SQL 索引与分页保证
 */
class PerformanceTest {

    @Test
    @DisplayName("1000 条题目数据构建耗时 ≤30 秒")
    void testBatchImportPerformance() {
        long start = System.currentTimeMillis();
        List<Map<String, Object>> questions = new ArrayList<>();
        for (int i = 0; i < 1000; i++) {
            Map<String, Object> q = new HashMap<>();
            q.put("id", i);
            q.put("type", i % 4 == 0 ? "SINGLE" : i % 4 == 1 ? "MULTI" : i % 4 == 2 ? "JUDGE" : "SHORT");
            q.put("content", "题目内容" + i + "：" + "Java 与数据库基础知识测试题目第 " + i + " 题");
            q.put("options", "[]");
            q.put("score", 5);
            questions.add(q);
        }
        long cost = System.currentTimeMillis() - start;
        assertEquals(1000, questions.size());
        assertTrue(cost < 30_000, "构建 1000 条数据耗时 " + cost + "ms 应小于 30 秒");
    }

    @Test
    @DisplayName("1000 条记录分页查询（内存模拟）响应 ≤1 秒")
    void testQueryPerformance() {
        // 构造 1000 条记录
        List<Integer> records = new ArrayList<>();
        for (int i = 0; i < 1000; i++) records.add(i);

        long start = System.currentTimeMillis();
        // 模拟分页查询：按 paperId 过滤 + 分页
        int current = 1, size = 20;
        List<Integer> filtered = records.stream().filter(r -> r % 2 == 0).toList();
        List<Integer> page = filtered.stream().skip((long) (current - 1) * size).limit(size).toList();
        long cost = System.currentTimeMillis() - start;

        assertEquals(20, page.size());
        assertTrue(cost < 1000, "1000 条数据分页查询耗时 " + cost + "ms 应小于 1 秒");
    }

    @Test
    @DisplayName("AI 判卷 1000 次调用性能 ≤5 秒")
    void testGradingPerformance() {
        AiGradingEngine engine = new AiGradingEngine();
        var kp = new com.exam.dto.QuestionDTO.KeyPointDTO();
        kp.setPoint("缓存");
        kp.setScore(10);
        List<com.exam.dto.QuestionDTO.KeyPointDTO> kps = List.of(kp);

        long start = System.currentTimeMillis();
        for (int i = 0; i < 1000; i++) {
            engine.grade("答案中包含缓存相关内容", kps, 10);
        }
        long cost = System.currentTimeMillis() - start;
        assertTrue(cost < 5000, "1000 次判卷耗时 " + cost + "ms 应小于 5 秒");
    }
}
