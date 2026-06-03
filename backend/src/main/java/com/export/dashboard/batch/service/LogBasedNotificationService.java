package com.export.dashboard.batch.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 로그 기반 배치 알림 구현체
 * 운영 환경에서는 이메일/Slack 구현체로 교체하거나 추가 등록 가능
 *
 * 확장 방법:
 * 1. BatchNotificationService 인터페이스 구현 (EmailNotificationService, SlackNotificationService 등)
 * 2. @Primary 또는 CompositeNotificationService로 다중 채널 동시 발송
 */
@Service
public class LogBasedNotificationService implements BatchNotificationService {

    private static final Logger logger = LoggerFactory.getLogger(LogBasedNotificationService.class);

    @Override
    public void notifyJobSuccess(String jobName, long processedCount, long durationSeconds) {
        logger.info("========================================");
        logger.info("[배치 성공 알림]");
        logger.info("  Job     : {}", jobName);
        logger.info("  처리 건수 : {} 건", processedCount);
        logger.info("  소요 시간 : {} 초", durationSeconds);
        logger.info("========================================");
    }

    @Override
    public void notifyJobFailure(String jobName, List<Throwable> exceptions) {
        logger.error("========================================");
        logger.error("[배치 실패 알림]");
        logger.error("  Job     : {}", jobName);
        logger.error("  실패 원인 : {} 건", exceptions.size());
        exceptions.forEach(ex ->
            logger.error("  - {}: {}", ex.getClass().getSimpleName(), ex.getMessage())
        );
        logger.error("========================================");
    }

    @Override
    public void notifyValidationWarning(String jobName, String message) {
        logger.warn("========================================");
        logger.warn("[배치 검증 경고]");
        logger.warn("  Job     : {}", jobName);
        logger.warn("  경고 내용 : {}", message);
        logger.warn("========================================");
    }
}
