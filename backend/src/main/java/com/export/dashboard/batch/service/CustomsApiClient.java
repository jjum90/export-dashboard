package com.export.dashboard.batch.service;

import com.export.dashboard.batch.model.CustomsApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 관세청 API Feign Client (apis.data.go.kr/1220000/Itemtrade)
 */
@FeignClient(
    name = "customs-api",
    url = "${customs.api.base-url}",
    configuration = com.export.dashboard.batch.config.FeignClientConfiguration.class
)
public interface CustomsApiClient {

    @GetMapping("/getItemtradeList")
    CustomsApiResponse getTradeStatistics(
        @RequestParam("serviceKey") String serviceKey,
        @RequestParam("strtYymm") String strtYymm,
        @RequestParam("endYymm") String endYymm,
        @RequestParam(value = "hsSgn", required = false) String hsSgn
    );

    @GetMapping("/getItemtradeList")
    CustomsApiResponse getTradeStatisticsPaged(
        @RequestParam("serviceKey") String serviceKey,
        @RequestParam("strtYymm") String strtYymm,
        @RequestParam("endYymm") String endYymm,
        @RequestParam(value = "hsSgn", required = false) String hsSgn,
        @RequestParam(value = "pageNo", defaultValue = "1") int pageNo,
        @RequestParam(value = "numOfRows", defaultValue = "100") int numOfRows
    );
}
