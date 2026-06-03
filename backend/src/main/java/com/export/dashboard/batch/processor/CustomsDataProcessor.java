package com.export.dashboard.batch.processor;

import com.export.dashboard.batch.model.CustomsApiResponse;
import com.export.dashboard.domain.model.*;
import com.export.dashboard.domain.repository.CountryRepository;
import com.export.dashboard.domain.repository.ProductCategoryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;

/**
 * 관세청 API 데이터를 ExportStatistic 엔티티로 변환하는 Processor
 */
@Component
public class CustomsDataProcessor implements ItemProcessor<CustomsApiResponse.TradeData, ExportStatistic> {

    private static final Logger logger = LoggerFactory.getLogger(CustomsDataProcessor.class);
    private static final DateTimeFormatter YEAR_MONTH_FORMATTER = DateTimeFormatter.ofPattern("yyyyMM");
    private static final DateTimeFormatter YEAR_MONTH_DOT_FORMATTER = DateTimeFormatter.ofPattern("yyyy.MM");
    private final CountryRepository countryRepository;
    private final ProductCategoryRepository productCategoryRepository;

    private final java.util.Map<String, Country> countryCache = new java.util.concurrent.ConcurrentHashMap<>();

    public CustomsDataProcessor(
        CountryRepository countryRepository,
        ProductCategoryRepository productCategoryRepository
    ) {
        this.countryRepository = countryRepository;
        this.productCategoryRepository = productCategoryRepository;
    }

    @Override
    public ExportStatistic process(CustomsApiResponse.TradeData item) throws Exception {
        try {
            // 1. 국가코드(cntyCd)로 Country 조회 — 없으면 skip
            String cntyCd = item.getCntyCd();
            if (cntyCd == null || cntyCd.isBlank()) {
                logger.warn("국가코드 없는 데이터 skip: hsCode={}, year={}", item.getHsCode(), item.getYear());
                return null;
            }

            Country country = countryCache.computeIfAbsent(cntyCd, code -> {
                try {
                    return countryRepository.findByCountryCode(CountryCode.from(code))
                        .orElse(null);
                } catch (Exception e) {
                    logger.warn("국가 조회 실패: cntyCd={}, error={}", code, e.getMessage());
                    return null;
                }
            });

            if (country == null) {
                logger.debug("DB에 등록되지 않은 국가 skip: cntyCd={}", cntyCd);
                return null;
            }

            // 2. ProductCategory 조회 또는 생성
            ProductCategory productCategory = getOrCreateProductCategory(item);

            // 3. 기간 파싱
            ExportPeriod period = parsePeriod(item.getYear());

            // 4. 금액 및 중량 파싱
            BigDecimal exportValue = item.getExpDlrAsBigDecimal();
            BigDecimal exportWeight = item.getExpWgtAsBigDecimal();
            BigDecimal importValue = item.getImpDlrAsBigDecimal();
            BigDecimal importWeight = item.getImpWgtAsBigDecimal();
            BigDecimal balanceOfPayments = item.getBalPaymentsAsBigDecimal();

            // 5. ExportStatistic 생성
            ExportStatistic statistic = ExportStatistic.create(
                country,
                productCategory,
                period.year(),
                period.month(),
                exportValue
            );

            // 6. 수출 중량 업데이트
            if (exportWeight != null && exportWeight.compareTo(BigDecimal.ZERO) > 0) {
                statistic.updateWeight(exportWeight);
            }

            // 7. 수입 데이터 업데이트
            if (importValue != null && importValue.compareTo(BigDecimal.ZERO) > 0) {
                statistic.updateImportData(
                    Money.usd(importValue),
                    importWeight,
                    balanceOfPayments
                );
            }

            // 8. 데이터 출처 표시
            statistic.markAsCustomsApiData();

            logger.debug("관세청 데이터 변환 완료: cntyCd={}, hsCode={}, period={}, exportValue={}",
                cntyCd, item.getHsCode(), period, exportValue);

            return statistic;

        } catch (Exception e) {
            logger.error("관세청 데이터 처리 실패: cntyCd={}, hsCode={}, error={}",
                item.getCntyCd(), item.getHsCode(), e.getMessage(), e);
            // 처리 실패한 항목은 건너뛰기
            return null;
        }
    }

    /**
     * ProductCategory 조회 또는 생성
     */
    private ProductCategory getOrCreateProductCategory(CustomsApiResponse.TradeData item) {
        String hsCode = item.getHsCode();
        String productName = item.getStatKor();

        return productCategoryRepository.findByHsCode(HsCode.from(hsCode, determineHsLevel(hsCode)))
            .orElseGet(() -> {
                logger.info("새로운 ProductCategory 생성: hsCode={}, name={}", hsCode, productName);

                ProductCategory newCategory = ProductCategory.create(
                    hsCode,
                    determineHsLevel(hsCode),
                    productName != null ? productName : "Unknown",
                    productName != null ? productName : "Unknown"
                );

                return productCategoryRepository.save(newCategory);
            });
    }

    /**
     * HS코드 레벨 결정 (level * 2 = 자릿수 규칙)
     * Level 1=2자리, Level 2=4자리, Level 3=6자리, Level 4=8자리, Level 5=10자리
     */
    private int determineHsLevel(String hsCode) {
        if (hsCode == null) {
            return 1;
        }
        int length = hsCode.trim().length();
        int level = length / 2;
        return Math.max(1, Math.min(5, level));
    }

    /**
     * 기간 문자열을 ExportPeriod로 파싱
     *
     * @param yearMonth YYYYMM 형식
     * @return ExportPeriod
     */
    private ExportPeriod parsePeriod(String yearMonth) {
        try {
            DateTimeFormatter formatter = (yearMonth != null && yearMonth.contains("."))
                ? YEAR_MONTH_DOT_FORMATTER : YEAR_MONTH_FORMATTER;
            YearMonth ym = YearMonth.parse(yearMonth, formatter);
            return ExportPeriod.of(ym.getYear(), ym.getMonthValue());
        } catch (Exception e) {
            logger.error("기간 파싱 실패: {}", yearMonth, e);
            throw new IllegalArgumentException("잘못된 기간 형식: " + yearMonth);
        }
    }
}
