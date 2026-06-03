package com.export.dashboard.batch.reader;

import com.export.dashboard.batch.model.CustomsApiResponse;
import com.export.dashboard.batch.model.ItProductCode;
import com.export.dashboard.batch.service.CustomsApiService;
import com.export.dashboard.batch.service.ItProductFilterService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomsApiItemReaderTest {

    @Mock
    private CustomsApiService customsApiService;

    private ItProductFilterService itProductFilterService;
    private CustomsApiItemReader reader;

    @BeforeEach
    void setUp() {
        itProductFilterService = new ItProductFilterService();
        itProductFilterService.loadProductCodes(List.of(
            new ItProductCode("8542", "전자집적회로", "IC"),
            new ItProductCode("8471", "자동자료처리기계", "컴퓨터")
        ));

        reader = new CustomsApiItemReader(
            customsApiService,
            itProductFilterService,
            "202301",
            "202301"
        );
    }

    @Test
    @DisplayName("API 데이터 로드 후 IT 제품만 필터링하여 반환")
    void read_filtersItProductsOnly() throws Exception {
        List<CustomsApiResponse.TradeData> apiData = List.of(
            buildTradeData("8542"),  // IT 제품
            buildTradeData("8471"),  // IT 제품
            buildTradeData("0901"),  // 비IT 제품 (커피)
            buildTradeData("2710")   // 비IT 제품 (석유)
        );

        when(customsApiService.getAllTradeStatistics(anyString(), anyString(), any()))
            .thenReturn(apiData);

        CustomsApiResponse.TradeData first = reader.read();
        CustomsApiResponse.TradeData second = reader.read();
        CustomsApiResponse.TradeData third = reader.read();

        assertThat(first).isNotNull();
        assertThat(second).isNotNull();
        assertThat(third).isNull(); // IT 제품 2건만 반환 후 null

        assertThat(first.getHsCode()).isIn("8542", "8471");
        assertThat(second.getHsCode()).isIn("8542", "8471");
    }

    @Test
    @DisplayName("빈 API 응답 시 null 반환")
    void read_withEmptyResponse_returnsNull() throws Exception {
        when(customsApiService.getAllTradeStatistics(anyString(), anyString(), any()))
            .thenReturn(List.of());

        CustomsApiResponse.TradeData result = reader.read();

        assertThat(result).isNull();
    }

    @Test
    @DisplayName("IT 제품이 없는 응답 시 null 반환")
    void read_withNoItProducts_returnsNull() throws Exception {
        List<CustomsApiResponse.TradeData> nonItData = List.of(
            buildTradeData("0901"),
            buildTradeData("2710")
        );

        when(customsApiService.getAllTradeStatistics(anyString(), anyString(), any()))
            .thenReturn(nonItData);

        CustomsApiResponse.TradeData result = reader.read();

        assertThat(result).isNull();
    }

    @Test
    @DisplayName("데이터는 한 번만 로드됨 (중복 API 호출 방지)")
    void read_loadDataOnlyOnce() throws Exception {
        when(customsApiService.getAllTradeStatistics(anyString(), anyString(), any()))
            .thenReturn(List.of(buildTradeData("8542")));

        reader.read(); // 첫 번째 read → 데이터 로드
        reader.read(); // 두 번째 read → 이미 로드된 iterator 사용

        verify(customsApiService, times(1))
            .getAllTradeStatistics(anyString(), anyString(), any());
    }

    @Test
    @DisplayName("reset 후 재로드됨")
    void read_afterReset_reloadsData() throws Exception {
        when(customsApiService.getAllTradeStatistics(anyString(), anyString(), any()))
            .thenReturn(List.of(buildTradeData("8542")));

        reader.read();
        reader.reset();
        reader.read();

        verify(customsApiService, times(2))
            .getAllTradeStatistics(anyString(), anyString(), any());
    }

    @Test
    @DisplayName("하위 HS코드도 IT 제품으로 필터링됨")
    void read_withSubHsCode_filtersAsItProduct() throws Exception {
        List<CustomsApiResponse.TradeData> apiData = List.of(
            buildTradeData("854210"), // 8542의 하위 코드
            buildTradeData("1234")    // 비IT
        );

        when(customsApiService.getAllTradeStatistics(anyString(), anyString(), any()))
            .thenReturn(apiData);

        CustomsApiResponse.TradeData result = reader.read();

        assertThat(result).isNotNull();
        assertThat(result.getHsCode()).isEqualTo("854210");
    }

    private CustomsApiResponse.TradeData buildTradeData(String hsCode) {
        CustomsApiResponse.TradeData data = new CustomsApiResponse.TradeData();
        data.setHsCode(hsCode);
        data.setYear("202301");
        data.setExpDlr("1000000");
        data.setImpDlr("500000");
        return data;
    }
}
