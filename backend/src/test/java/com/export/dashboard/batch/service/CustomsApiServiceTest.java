package com.export.dashboard.batch.service;

import com.export.dashboard.batch.config.CustomsApiProperties;
import com.export.dashboard.batch.exception.CustomsApiException;
import com.export.dashboard.batch.model.CustomsApiResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomsApiServiceTest {

    @Mock
    private CustomsApiClient customsApiClient;

    @Mock
    private CustomsApiProperties customsApiProperties;

    @InjectMocks
    private CustomsApiService customsApiService;

    @BeforeEach
    void setUp() {
        when(customsApiProperties.getServiceKey()).thenReturn("TEST_API_KEY");
    }

    @Test
    @DisplayName("API 키 미설정 시 예외 발생")
    void getTradeStatistics_withoutApiKey_throwsException() {
        when(customsApiProperties.getServiceKey()).thenReturn("YOUR_API_KEY");

        assertThatThrownBy(() ->
            customsApiService.getTradeStatistics("202301", "202301", null)
        ).isInstanceOf(CustomsApiException.class)
         .hasMessageContaining("서비스 키");
    }

    @Test
    @DisplayName("API 키 null일 때 예외 발생")
    void getTradeStatistics_withNullApiKey_throwsException() {
        when(customsApiProperties.getServiceKey()).thenReturn(null);

        assertThatThrownBy(() ->
            customsApiService.getTradeStatistics("202301", "202301", null)
        ).isInstanceOf(CustomsApiException.class);
    }

    @Test
    @DisplayName("API 응답 정상 처리")
    void getTradeStatistics_withValidResponse_returnsData() {
        CustomsApiResponse.TradeData tradeData = new CustomsApiResponse.TradeData();
        tradeData.setYear("202301");
        tradeData.setHsCode("8542");
        tradeData.setExpDlr("1000000");

        CustomsApiResponse response = new CustomsApiResponse();
        response.setTradeDataList(List.of(tradeData));

        when(customsApiClient.getTradeStatistics(anyString(), anyString(), anyString(), any()))
            .thenReturn(response);

        CustomsApiResponse result = customsApiService.getTradeStatistics("202301", "202301", null);

        assertThat(result).isNotNull();
        assertThat(result.getTradeDataList()).hasSize(1);
        assertThat(result.getTradeDataList().get(0).getHsCode()).isEqualTo("8542");
    }

    @Test
    @DisplayName("API 응답 null일 때 빈 응답 반환")
    void getTradeStatistics_withNullResponse_returnsEmptyList() {
        when(customsApiClient.getTradeStatistics(anyString(), anyString(), anyString(), any()))
            .thenReturn(null);

        CustomsApiResponse result = customsApiService.getTradeStatistics("202301", "202301", null);

        assertThat(result).isNotNull();
        assertThat(result.getTradeDataList()).isEmpty();
    }

    @Test
    @DisplayName("isApiKeyConfigured - 유효한 키 반환 true")
    void isApiKeyConfigured_withValidKey_returnsTrue() {
        assertThat(customsApiService.isApiKeyConfigured()).isTrue();
    }

    @Test
    @DisplayName("isApiKeyConfigured - 기본값 키 반환 false")
    void isApiKeyConfigured_withDefaultKey_returnsFalse() {
        when(customsApiProperties.getServiceKey()).thenReturn("YOUR_API_KEY");
        assertThat(customsApiService.isApiKeyConfigured()).isFalse();
    }

    @Test
    @DisplayName("getAllTradeStatistics - 단일 페이지 (페이징 정보 없음)")
    void getAllTradeStatistics_singlePage_returnsAllData() {
        CustomsApiResponse.TradeData tradeData1 = buildTradeData("8542", "202301");
        CustomsApiResponse.TradeData tradeData2 = buildTradeData("8471", "202301");

        CustomsApiResponse response = new CustomsApiResponse();
        response.setTradeDataList(List.of(tradeData1, tradeData2));
        // 페이징 정보 없음 → hasMorePages() == false

        when(customsApiClient.getTradeStatisticsPaged(anyString(), anyString(), anyString(), any(), anyInt(), anyInt()))
            .thenReturn(response);

        List<CustomsApiResponse.TradeData> result =
            customsApiService.getAllTradeStatistics("202301", "202301", null);

        assertThat(result).hasSize(2);
        verify(customsApiClient, times(1))
            .getTradeStatisticsPaged(anyString(), anyString(), anyString(), any(), anyInt(), anyInt());
    }

    @Test
    @DisplayName("getAllTradeStatistics - 다중 페이지 전체 수집")
    void getAllTradeStatistics_multiplePages_collectsAllData() {
        CustomsApiResponse page1 = new CustomsApiResponse();
        page1.setTradeDataList(List.of(buildTradeData("8542", "202301")));
        page1.setTotalCount(200);
        page1.setPageNo(1);
        page1.setNumOfRows(100);

        CustomsApiResponse page2 = new CustomsApiResponse();
        page2.setTradeDataList(List.of(buildTradeData("8471", "202301")));
        page2.setTotalCount(200);
        page2.setPageNo(2);
        page2.setNumOfRows(100);

        when(customsApiClient.getTradeStatisticsPaged(anyString(), anyString(), anyString(), any(), eq(1), anyInt()))
            .thenReturn(page1);
        when(customsApiClient.getTradeStatisticsPaged(anyString(), anyString(), anyString(), any(), eq(2), anyInt()))
            .thenReturn(page2);

        List<CustomsApiResponse.TradeData> result =
            customsApiService.getAllTradeStatistics("202301", "202301", null);

        assertThat(result).hasSize(2);
        verify(customsApiClient, times(2))
            .getTradeStatisticsPaged(anyString(), anyString(), anyString(), any(), anyInt(), anyInt());
    }

    @Test
    @DisplayName("getAllTradeStatistics - 빈 응답 시 빈 목록 반환")
    void getAllTradeStatistics_emptyResponse_returnsEmptyList() {
        CustomsApiResponse emptyResponse = new CustomsApiResponse();
        emptyResponse.setTradeDataList(Collections.emptyList());

        when(customsApiClient.getTradeStatisticsPaged(anyString(), anyString(), anyString(), any(), anyInt(), anyInt()))
            .thenReturn(emptyResponse);

        List<CustomsApiResponse.TradeData> result =
            customsApiService.getAllTradeStatistics("202301", "202301", null);

        assertThat(result).isEmpty();
    }

    private CustomsApiResponse.TradeData buildTradeData(String hsCode, String year) {
        CustomsApiResponse.TradeData data = new CustomsApiResponse.TradeData();
        data.setHsCode(hsCode);
        data.setYear(year);
        data.setExpDlr("1000000");
        data.setImpDlr("500000");
        return data;
    }
}
