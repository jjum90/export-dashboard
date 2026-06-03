package com.export.dashboard.batch.job;

import com.export.dashboard.batch.config.CustomsBatchProperties;
import com.export.dashboard.batch.listener.CustomsDataSyncJobListener;
import com.export.dashboard.batch.listener.CustomsDataSyncStepListener;
import com.export.dashboard.batch.model.CustomsApiResponse;
import com.export.dashboard.batch.model.ItProductCode;
import com.export.dashboard.batch.processor.CustomsDataProcessor;
import com.export.dashboard.batch.reader.CustomsApiItemReader;
import com.export.dashboard.batch.service.BatchNotificationService;
import com.export.dashboard.batch.service.CustomsApiService;
import com.export.dashboard.batch.service.ExcelReaderService;
import com.export.dashboard.batch.service.ItProductFilterService;
import com.export.dashboard.batch.writer.TradeStatisticWriter;
import com.export.dashboard.domain.model.ExportStatistic;
import com.export.dashboard.domain.repository.ExportStatisticRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.batch.repeat.RepeatStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 관세청 데이터 동기화 배치 작업 설정
 *
 * Job 구조:
 * 1. Step 1: IT 제품 코드 로드 (Excel → Memory)
 * 2. Step 2: API 호출 및 데이터 수집 (Chunk-based)
 * 3. Step 3: 데이터 검증 및 통계
 */
@Configuration
public class CustomsDataSyncJobConfiguration {

    private static final Logger logger = LoggerFactory.getLogger(CustomsDataSyncJobConfiguration.class);
    private static final DateTimeFormatter YEAR_MONTH_FORMATTER = DateTimeFormatter.ofPattern("yyyyMM");

    private final JobRepository jobRepository;
    private final PlatformTransactionManager transactionManager;
    private final CustomsBatchProperties batchProperties;
    private final ExcelReaderService excelReaderService;
    private final ItProductFilterService itProductFilterService;
    private final CustomsApiService customsApiService;
    private final CustomsDataProcessor customsDataProcessor;
    private final TradeStatisticWriter tradeStatisticWriter;
    private final CustomsDataSyncJobListener jobListener;
    private final CustomsDataSyncStepListener stepListener;
    private final ExportStatisticRepository exportStatisticRepository;
    private final BatchNotificationService notificationService;

    public CustomsDataSyncJobConfiguration(
        JobRepository jobRepository,
        PlatformTransactionManager transactionManager,
        CustomsBatchProperties batchProperties,
        ExcelReaderService excelReaderService,
        ItProductFilterService itProductFilterService,
        CustomsApiService customsApiService,
        CustomsDataProcessor customsDataProcessor,
        TradeStatisticWriter tradeStatisticWriter,
        CustomsDataSyncJobListener jobListener,
        CustomsDataSyncStepListener stepListener,
        ExportStatisticRepository exportStatisticRepository,
        BatchNotificationService notificationService
    ) {
        this.jobRepository = jobRepository;
        this.transactionManager = transactionManager;
        this.batchProperties = batchProperties;
        this.excelReaderService = excelReaderService;
        this.itProductFilterService = itProductFilterService;
        this.customsApiService = customsApiService;
        this.customsDataProcessor = customsDataProcessor;
        this.tradeStatisticWriter = tradeStatisticWriter;
        this.jobListener = jobListener;
        this.stepListener = stepListener;
        this.exportStatisticRepository = exportStatisticRepository;
        this.notificationService = notificationService;
    }

    /**
     * 관세청 데이터 동기화 Job
     */
    @Bean
    public Job customsDataSyncJob(Step syncTradeDataStep) {
        return new JobBuilder("customsDataSyncJob", jobRepository)
            .listener(jobListener)
            .start(loadItProductCodesStep())
            .next(syncTradeDataStep)
            .next(validateDataStep())
            .build();
    }

    /**
     * Step 1: IT 제품 코드 로드 (Excel → Memory)
     */
    @Bean
    public Step loadItProductCodesStep() {
        return new StepBuilder("loadItProductCodesStep", jobRepository)
            .tasklet(loadItProductCodesTasklet(), transactionManager)
            .listener(stepListener)
            .build();
    }

    /**
     * IT 제품 코드 로드 Tasklet
     */
    @Bean
    public Tasklet loadItProductCodesTasklet() {
        return (contribution, chunkContext) -> {
            logger.info("=== Step 1: IT 제품 코드 로드 시작 ===");

            String excelFilePath = batchProperties.getExcelFilePath();
            List<ItProductCode> productCodes = excelReaderService.loadItProductCodes(excelFilePath);

            itProductFilterService.loadProductCodes(productCodes);

            logger.info("IT 제품 코드 {} 건 메모리에 로드 완료", productCodes.size());

            // ExecutionContext에 저장 (다음 Step에서 사용)
            chunkContext.getStepContext()
                .getStepExecution()
                .getJobExecution()
                .getExecutionContext()
                .putInt("productCodeCount", productCodes.size());

            return RepeatStatus.FINISHED;
        };
    }

    /**
     * Step 2: API 호출 및 데이터 수집 (Chunk-based)
     */
    @Bean
    public Step syncTradeDataStep(CustomsApiItemReader customsApiItemReader) {
        return new StepBuilder("syncTradeDataStep", jobRepository)
            .<CustomsApiResponse.TradeData, ExportStatistic>chunk(batchProperties.getChunkSize(), transactionManager)
            .reader(customsApiItemReader)
            .processor(customsDataProcessor)
            .writer(tradeStatisticWriter)
            .listener(stepListener)
            .build();
    }

    /**
     * Customs API Item Reader - Job Parameter로 년월 주입
     */
    @Bean
    @StepScope
    public CustomsApiItemReader customsApiItemReader(
        @Value("#{jobParameters['yearMonth']}") String yearMonth
    ) {
        String targetYearMonth = yearMonth != null
            ? yearMonth
            : YearMonth.now().minusMonths(1).format(YEAR_MONTH_FORMATTER);

        return new CustomsApiItemReader(
            customsApiService,
            itProductFilterService,
            targetYearMonth,
            targetYearMonth
        );
    }

    /**
     * Step 3: 데이터 검증 및 통계
     */
    @Bean
    public Step validateDataStep() {
        return new StepBuilder("validateDataStep", jobRepository)
            .tasklet(validateDataTasklet(), transactionManager)
            .listener(stepListener)
            .build();
    }

    /**
     * 데이터 검증 Tasklet
     * - 저장된 CUSTOMS_API 데이터 건수 확인
     * - 음수 수출 금액 이상치 탐지
     * - 단일 품목 최대 수출액 임계값 검사
     */
    @Bean
    public Tasklet validateDataTasklet() {
        return (contribution, chunkContext) -> {
            logger.info("=== Step 3: 데이터 검증 시작 ===");

            var jobExecution = chunkContext.getStepContext()
                .getStepExecution()
                .getJobExecution();

            int productCodeCount = jobExecution.getExecutionContext()
                .getInt("productCodeCount", 0);

            // 대상 년월 계산 (Step2에서 처리한 기간: 지난 달)
            YearMonth targetMonth = YearMonth.now().minusMonths(1);
            int year = targetMonth.getYear();
            int month = targetMonth.getMonthValue();
            String jobName = jobExecution.getJobInstance().getJobName();

            // 1. CUSTOMS_API 데이터 저장 건수 확인
            Long savedCount = exportStatisticRepository.countByDataSourceAndPeriod(
                "CUSTOMS_API", year, month);
            logger.info("검증: {}년 {}월 CUSTOMS_API 데이터 {} 건 저장됨", year, month, savedCount);

            if (savedCount == 0 && productCodeCount > 0) {
                String warning = String.format(
                    "%d년 %d월 IT 제품 코드 %d건 조회했으나 저장된 CUSTOMS_API 데이터가 없습니다. " +
                    "API 키 또는 응답을 확인하세요.", year, month, productCodeCount);
                logger.warn(warning);
                notificationService.notifyValidationWarning(jobName, warning);
            }

            // 2. 음수 수출 금액 이상치 탐지
            Long negativeCount = exportStatisticRepository.countNegativeExportValues();
            if (negativeCount > 0) {
                String warning = String.format("수출 금액이 음수인 데이터 %d건이 존재합니다.", negativeCount);
                logger.warn(warning);
                notificationService.notifyValidationWarning(jobName, warning);
            } else {
                logger.info("검증: 음수 수출 금액 이상 데이터 없음");
            }

            // 3. 단일 품목 최대 수출액 임계값 검사 (1조 달러 초과 시 경고)
            BigDecimal maxValue = exportStatisticRepository.getMaxExportValueByDataSourceAndPeriod(
                "CUSTOMS_API", year, month);
            BigDecimal threshold = new BigDecimal("1000000000000"); // 1조 달러
            if (maxValue != null && maxValue.compareTo(threshold) > 0) {
                String warning = String.format(
                    "단일 품목 수출액이 1조 달러를 초과합니다: %.2f USD (이상치 의심)", maxValue);
                logger.warn(warning);
                notificationService.notifyValidationWarning(jobName, warning);
            }

            logger.info("=== Step 3: 데이터 검증 완료 ===");
            logger.info("검증 요약 - IT 제품 코드: {} 건, 저장 건수: {} 건, 이상 건수: {} 건",
                productCodeCount, savedCount, negativeCount);

            return RepeatStatus.FINISHED;
        };
    }
}
