package com.export.dashboard.batch.service;

import com.export.dashboard.batch.model.CustomsApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 관세청 API Feign Client
 * 관세청 공공 API를 통해 무역 통계 데이터 조회
 */
@FeignClient(
    name = "customs-api",
    url = "${customs.api.base-url}",
    configuration = com.export.dashboard.batch.config.FeignClientConfiguration.class
)
public interface CustomsApiClient {

    /**
     * 무역통계 조회 API
     *
     * @param serviceKey API 인증키
     * @param strtYymm   시작년월 (YYYYMM)
     * @param endYymm    종료년월 (YYYYMM)
     * @param hsSgn      품목코드 (선택, HS코드)
     * @return 무역 통계 응답
     */
    /**
     * 무역통계 조회 (기본 - 페이징 없음)
     */
    @GetMapping("/TexpimpMtYyQy")
    CustomsApiResponse getTradeStatistics(
        @RequestParam("serviceKey") String serviceKey,
        @RequestParam("strtYymm") String strtYymm,
        @RequestParam("endYymm") String endYymm,
        @RequestParam(value = "hsSgn", required = false) String hsSgn
    );

    /**
     * 무역통계 조회 (페이징)
     * 관세청 API가 페이징을 지원하는 경우 pageNo/numOfRows 파라미터 사용
     * API 호출 제한: 초당 5건(RateLimiter), 최대 4회 Retry (Exponential Backoff: 1s→2s→4s→8s)
     *
     * @param pageNo    페이지 번호 (1-based)
     * @param numOfRows 페이지당 건수 (최대 100 권장)
     */
    @GetMapping("/TexpimpMtYyQy")
    CustomsApiResponse getTradeStatisticsPaged(
        @RequestParam("serviceKey") String serviceKey,
        @RequestParam("strtYymm") String strtYymm,
        @RequestParam("endYymm") String endYymm,
        @RequestParam(value = "hsSgn", required = false) String hsSgn,
        @RequestParam(value = "pageNo", defaultValue = "1") int pageNo,
        @RequestParam(value = "numOfRows", defaultValue = "100") int numOfRows
    );
}
