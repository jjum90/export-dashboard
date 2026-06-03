package com.export.dashboard.batch.listener;

import com.export.dashboard.batch.service.BatchNotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobExecutionListener;
import org.springframework.batch.core.StepExecution;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

/**
 * 관세청 데이터 동기화 Job Listener
 * Job 시작/종료 시 로깅 및 알림 발송
 */
@Component
public class CustomsDataSyncJobListener implements JobExecutionListener {

    private static final Logger logger = LoggerFactory.getLogger(CustomsDataSyncJobListener.class);

    private final BatchNotificationService notificationService;

    public CustomsDataSyncJobListener(BatchNotificationService notificationService) {
        this.notificationService = notificationService;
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
}
