package com.export.dashboard.batch.service;

import com.export.dashboard.batch.model.CustomsApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 관세청 국가별 품목 무역통계 API Feign Client
 * (apis.data.go.kr/1220000/Countryitrade)
 *
 * getItemtradeList(품목 집계)와 달리 국가코드(cntyCd)별로 분리된 데이터를 반환한다.
 */
@FeignClient(
    name = "country-trade-api",
    url = "${customs.api.country-trade-base-url}",
    configuration = com.export.dashboard.batch.config.FeignClientConfiguration.class
)
public interface CountryTradeApiClient {

    @GetMapping("/getCountryitradeList")
    CustomsApiResponse getCountryTradeStatistics(
        @RequestParam("serviceKey") String serviceKey,
        @RequestParam("strtYymm") String strtYymm,
        @RequestParam("endYymm") String endYymm,
        @RequestParam(value = "cntyCd", required = false) String cntyCd,
        @RequestParam(value = "hsSgn", required = false) String hsSgn,
        @RequestParam(value = "pageNo", defaultValue = "1") int pageNo,
        @RequestParam(value = "numOfRows", defaultValue = "100") int numOfRows
    );
}
