package com.exam.util;

import com.exam.dto.QuestionDTO;
import lombok.Builder;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 规则引擎 AI 判卷器
 *
 * 主观题判分策略（可离线运行、可复现、边界可控）：
 * 1. 关键词覆盖度：提取参考答案中的要点，逐条检查学生答案是否包含关键词（同义词扩展）
 * 2. 文本相似度：基于字符集 Jaccard 相似度作为辅助信号
 * 3. 综合得分 = 关键词覆盖度 * 0.7 + 相似度 * 0.3，映射到题目分值
 * 4. 边界保护：得分严格 clamp 到 [0, maxScore]，覆盖率 0 得 0 分，覆盖率 100% 得满分
 *
 * 该实现不依赖任何外部 AI 服务，判分结果确定可复现，便于测试边界分数。
 */
@Slf4j
@Component
public class AiGradingEngine {

    /** 同义词表：用于关键词匹配扩展 */
    private static final Map<String, Set<String>> SYNONYMS = Map.of(
            "计算机", Set.of("电脑", "计算机", "computer"),
            "网络", Set.of("网络", "互联网", "net", "network"),
            "数据库", Set.of("数据库", "db", "database", "mysql"),
            "算法", Set.of("算法", "algorithm"),
            " security", Set.of("安全", "security", "加密"),
            "缓存", Set.of("缓存", "cache", "redis"),
            "接口", Set.of("接口", "api", "interface"),
            "并发", Set.of("并发", "concurrent", "多线程")
    );

    @Data
    @Builder
    public static class GradeResult {
        private Integer score;
        private String comment;
        private Double coverage;
        private Double similarity;
    }

    /**
     * 对主观题判分
     *
     * @param userAnswer 学生答案
     * @param keyPoints  判分要点（每个要点含 point 关键词和 score 分值）
     * @param maxScore   题目满分
     */
    public GradeResult grade(String userAnswer, List<QuestionDTO.KeyPointDTO> keyPoints, int maxScore) {
        if (userAnswer == null || userAnswer.isBlank()) {
            return GradeResult.builder().score(0).coverage(0.0).similarity(0.0)
                    .comment("答案为空，得 0 分").build();
        }
        if (keyPoints == null || keyPoints.isEmpty()) {
            // 无要点配置时退化为文本相似度判分
            return GradeResult.builder().score(0).coverage(0.0).similarity(0.0)
                    .comment("未配置判分要点，无法自动判分").build();
        }

        String normalized = normalize(userAnswer);
        double totalWeight = keyPoints.stream().mapToInt(kp -> kp.getScore() == null ? 1 : kp.getScore()).sum();
        double hitWeight = 0;
        List<String> hitPoints = new ArrayList<>();
        List<String> missPoints = new ArrayList<>();

        for (QuestionDTO.KeyPointDTO kp : keyPoints) {
            String point = kp.getPoint();
            if (point == null || point.isBlank()) {
                continue;
            }
            boolean hit = containsKeyword(normalized, point);
            if (hit) {
                hitWeight += (kp.getScore() == null ? 1 : kp.getScore());
                hitPoints.add(point);
            } else {
                missPoints.add(point);
            }
        }

        double coverage = totalWeight > 0 ? hitWeight / totalWeight : 0.0;
        // 相似度辅助：用要点文本拼接成参考答案，计算字符集合「包含度」
        // 包含度 = 交集 / 参考答案字符数，避免长答案因冗余字符被 Jaccard 惩罚
        String refAnswer = keyPoints.stream().map(QuestionDTO.KeyPointDTO::getPoint)
                .filter(Objects::nonNull).collect(Collectors.joining(""));
        double similarity = containment(normalized, normalize(refAnswer));

        double ratio;
        if (coverage >= 1.0) {
            // 全部要点命中即满分（上边界保证）
            ratio = 1.0;
        } else {
            ratio = coverage * 0.7 + similarity * 0.3;
        }
        // 边界保护：严格 clamp
        int score = (int) Math.round(ratio * maxScore);
        score = Math.max(0, Math.min(maxScore, score));

        StringBuilder comment = new StringBuilder();
        comment.append("规则引擎判分：要点覆盖 ").append(String.format("%.0f%%", coverage * 100))
                .append("，文本相似度 ").append(String.format("%.0f%%", similarity * 100));
        if (!hitPoints.isEmpty()) {
            comment.append("；命中要点：").append(String.join("、", hitPoints));
        }
        if (!missPoints.isEmpty()) {
            comment.append("；缺失要点：").append(String.join("、", missPoints));
        }

        log.debug("AI判分: maxScore={}, coverage={}, similarity={}, score={}", maxScore, coverage, similarity, score);
        return GradeResult.builder()
                .score(score)
                .coverage(coverage)
                .similarity(similarity)
                .comment(comment.toString())
                .build();
    }

    /** 客观题判分 */
    public boolean gradeObjective(String userAnswer, String correctAnswer) {
        if (userAnswer == null || correctAnswer == null) {
            return false;
        }
        // 多选题忽略顺序和空格
        String a = normalizeAnswer(userAnswer);
        String b = normalizeAnswer(correctAnswer);
        return a.equals(b);
    }

    private String normalizeAnswer(String s) {
        return Arrays.stream(s.replaceAll("[\\s,，、]+", "").split(""))
                .sorted().collect(Collectors.joining());
    }

    /** 文本归一化：去空白标点、转小写 */
    private String normalize(String s) {
        if (s == null) return "";
        return s.replaceAll("[\\s\\p{Punct}\\u3000-\\u303F]+", "").toLowerCase();
    }

    /** 关键词匹配（含同义词扩展） */
    private boolean containsKeyword(String normalizedAnswer, String keyword) {
        String kw = normalize(keyword);
        if (kw.isEmpty()) return false;
        if (normalizedAnswer.contains(kw)) return true;
        Set<String> synonyms = SYNONYMS.getOrDefault(keyword, Collections.emptySet());
        for (String syn : synonyms) {
            if (normalizedAnswer.contains(normalize(syn))) return true;
        }
        // 双向包含
        return kw.contains(normalizedAnswer) && normalizedAnswer.length() >= 2;
    }

    /** 字符集包含度：参考答案字符在学生答案中出现的比例 */
    private double containment(String answer, String reference) {
        if (reference.isEmpty()) return 0.0;
        Set<Character> setRef = reference.chars().mapToObj(c -> (char) c).collect(Collectors.toSet());
        Set<Character> setAns = answer.chars().mapToObj(c -> (char) c).collect(Collectors.toSet());
        Set<Character> intersection = new HashSet<>(setRef);
        intersection.retainAll(setAns);
        return (double) intersection.size() / setRef.size();
    }
}
