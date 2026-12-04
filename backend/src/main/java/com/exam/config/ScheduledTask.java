package com.exam.config;

import com.exam.service.ExamService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 定时任务：处理超时未交卷的考试
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ScheduledTask {

    private final ExamService examService;

    @Scheduled(fixedDelay = 60000, initialDelay = 30000)
    public void handleOverdueExams() {
        try {
            int count = examService.handleOverdue();
            if (count > 0) log.info("本次处理超时考试 {} 场", count);
        } catch (Exception e) {
            log.error("处理超时考试异常", e);
        }
    }
}
