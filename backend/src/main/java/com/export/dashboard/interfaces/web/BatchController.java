package com.export.dashboard.interfaces.web;

import com.export.dashboard.batch.service.CustomsApiService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobParameters;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Map;

/**
 * 배치 작업 수동 실행 REST API
 */
@RestController
@RequestMapping("/batch")
@CrossOrigin(origins = "*")
public class BatchController {

    private static final Logger logger = LoggerFactory.getLogger(BatchController.class);
    private static final DateTimeFormatter YEAR_MONTH_FORMATTER = DateTimeFormatter.ofPattern("yyyyMM");

    private final JobLauncher jobLauncher;
    private final Job customsDataSyncJob;
    private final CustomsApiService customsApiService;

    public BatchController(
        JobLauncher jobLauncher,
        Job customsDataSyncJob,
        CustomsApiService customsApiService
    ) {
        this.jobLauncher = jobLauncher;
        this.customsDataSyncJob = customsDataSyncJob;
        this.customsApiService = customsApiService;
    }

    /**
     * 관세청 데이터 동기화 배치 수동 실행
     * 기본: 지난 달 데이터 동기화
     * 파라미터로 특정 년월 지정 가능 (예: ?yearMonth=202310)
     */
    @PostMapping("/customs-sync")
    public ResponseEntity<Map<String, Object>> triggerCustomsSync(
        @RequestParam(value = "yearMonth", required = false) String yearMonth
    ) {
        String targetYearMonth = yearMonth != null
            ? yearMonth
            : YearMonth.now().minusMonths(1).format(YEAR_MONTH_FORMATTER);

        if (!customsApiService.isApiKeyConfigured()) {
            return ResponseEntity.badRequest().body(Map.of(
                "status", "ERROR",
                "message", "CUSTOMS_API_SERVICE_KEY 환경변수가 설정되지 않았습니다."
            ));
        }

        try {
            logger.info("배치 수동 실행 요청: yearMonth={}", targetYearMonth);

            JobParameters jobParameters = new JobParametersBuilder()
                .addString("yearMonth", targetYearMonth)
                .addLong("timestamp", System.currentTimeMillis())
                .toJobParameters();

            JobExecution jobExecution = jobLauncher.run(customsDataSyncJob, jobParameters);

            return ResponseEntity.ok(Map.of(
                "status", jobExecution.getStatus().name(),
                "jobId", jobExecution.getJobId(),
                "yearMonth", targetYearMonth,
                "exitCode", jobExecution.getExitStatus().getExitCode(),
                "message", "배치 실행 완료"
            ));

        } catch (Exception e) {
            logger.error("배치 수동 실행 실패: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError().body(Map.of(
                "status", "ERROR",
                "message", e.getMessage()
            ));
        }
    }

    /**
     * API 키 설정 상태 확인
     */
    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> getStatus() {
        return ResponseEntity.ok(Map.of(
            "apiKeyConfigured", customsApiService.isApiKeyConfigured(),
            "message", customsApiService.isApiKeyConfigured()
                ? "API 키가 설정되어 있습니다."
                : "CUSTOMS_API_SERVICE_KEY 환경변수를 설정하세요."
        ));
    }
}
