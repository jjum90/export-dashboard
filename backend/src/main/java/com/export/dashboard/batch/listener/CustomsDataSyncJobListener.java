package com.export.dashboard.batch.listener;

import com.export.dashboard.batch.service.BatchNotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobExecutionListener;
import org.springframework.batch.core.StepExecution;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

/**
 * 관세청 데이터 동기화 Job Listener
 * Job 시작/종료 시 로깅 및 알림 발송
 */
@Component
public class CustomsDataSyncJobListener implements JobExecutionListener {

    private static final Logger logger = LoggerFactory.getLogger(CustomsDataSyncJobListener.class);

    private static final List<String> CACHES_TO_EVICT = List.of(
        "dashboard-summary", "export-statistics", "available-years",
        "export-analytics", "yearly-trend"
    );

    private final BatchNotificationService notificationService;
    private final CacheManager cacheManager;

    public CustomsDataSyncJobListener(BatchNotificationService notificationService, CacheManager cacheManager) {
        this.notificationService = notificationService;
        this.cacheManager = cacheManager;
    }

    @Override
    public void beforeJob(JobExecution jobExecution) {
        logger.info("========================================");
        logger.info("관세청 데이터 동기화 배치 시작");
        logger.info("Job Name: {}", jobExecution.getJobInstance().getJobName());
        logger.info("Job ID: {}", jobExecution.getJobId());
        logger.info("Start Time: {}", LocalDateTime.now());
        logger.info("========================================");
    }

    @Override
    public void afterJob(JobExecution jobExecution) {
        Duration duration = Duration.between(
            jobExecution.getStartTime().toInstant(ZoneOffset.UTC),
            jobExecution.getEndTime().toInstant(ZoneOffset.UTC)
        );

        logger.info("========================================");
        logger.info("관세청 데이터 동기화 배치 종료");
        logger.info("Job Name: {}", jobExecution.getJobInstance().getJobName());
        logger.info("Job ID: {}", jobExecution.getJobId());
        logger.info("Status: {}", jobExecution.getStatus());
        logger.info("Exit Status: {}", jobExecution.getExitStatus().getExitCode());
        logger.info("Duration: {} seconds", duration.getSeconds());

        String jobName = jobExecution.getJobInstance().getJobName();
        long durationSeconds = duration.getSeconds();

        if (jobExecution.getAllFailureExceptions().isEmpty()) {
            logger.info("배치 작업 성공");
            long processedCount = jobExecution.getStepExecutions().stream()
                .mapToLong(StepExecution::getWriteCount)
                .sum();
            evictCaches();
            notificationService.notifyJobSuccess(jobName, processedCount, durationSeconds);
        } else {
            logger.error("배치 작업 실패");
            jobExecution.getAllFailureExceptions().forEach(throwable ->
                logger.error("Failure: {}", throwable.getMessage(), throwable)
            );
            notificationService.notifyJobFailure(
                jobName, jobExecution.getAllFailureExceptions());
        }

        logger.info("========================================");
    }

    private void evictCaches() {
        CACHES_TO_EVICT.forEach(cacheName -> {
            var cache = cacheManager.getCache(cacheName);
            if (cache != null) {
                cache.clear();
                logger.info("캐시 무효화: {}", cacheName);
            }
        });
    }
}
