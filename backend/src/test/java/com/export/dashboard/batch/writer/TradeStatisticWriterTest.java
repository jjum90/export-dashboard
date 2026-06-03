package com.export.dashboard.batch.writer;

import com.export.dashboard.domain.model.*;
import com.export.dashboard.domain.repository.ExportStatisticRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.batch.item.Chunk;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TradeStatisticWriterTest {

    @Mock
    private ExportStatisticRepository exportStatisticRepository;

    @InjectMocks
    private TradeStatisticWriter writer;

    private Country worldCountry;
    private ProductCategory productCategory;

    @BeforeEach
    void setUp() {
        worldCountry = Country.create("WLD", "전체", "World", "전체", "전체");
        productCategory = ProductCategory.create("8542", 2, "전자집적회로", "Integrated Circuits");
    }

    @Test
    @DisplayName("신규 통계 데이터 INSERT")
    void write_newStatistic_insertsRecord() throws Exception {
        ExportStatistic newStatistic = buildStatistic(BigDecimal.valueOf(1_000_000));

        when(exportStatisticRepository.findByCountryAndProductCategoryAndPeriod(any(), any(), any(), any()))
            .thenReturn(Optional.empty());
        when(exportStatisticRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        writer.write(new Chunk<>(List.of(newStatistic)));

        ArgumentCaptor<ExportStatistic> captor = ArgumentCaptor.forClass(ExportStatistic.class);
        verify(exportStatisticRepository, times(1)).save(captor.capture());
        assertThat(captor.getValue().getExportValue().amount())
            .isEqualByComparingTo(BigDecimal.valueOf(1_000_000));
    }

    @Test
    @DisplayName("기존 통계 데이터 UPDATE")
    void write_existingStatistic_updatesRecord() throws Exception {
        ExportStatistic existing = buildStatistic(BigDecimal.valueOf(500_000));
        ExportStatistic updated = buildStatistic(BigDecimal.valueOf(1_500_000));
        updated.markAsCustomsApiData();

        when(exportStatisticRepository.findByCountryAndProductCategoryAndPeriod(any(), any(), any(), any()))
            .thenReturn(Optional.of(existing));
        when(exportStatisticRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        writer.write(new Chunk<>(List.of(updated)));

        ArgumentCaptor<ExportStatistic> captor = ArgumentCaptor.forClass(ExportStatistic.class);
        verify(exportStatisticRepository, times(1)).save(captor.capture());
        // 기존 객체가 업데이트되어 저장됨
        assertThat(captor.getValue().getExportValue().amount())
            .isEqualByComparingTo(BigDecimal.valueOf(1_500_000));
    }

    @Test
    @DisplayName("null 항목은 건너뜀")
    void write_withNullItem_skipsGracefully() throws Exception {
        // List.of()는 null 불허이므로 ArrayList 사용
        ArrayList<ExportStatistic> itemsWithNull = new ArrayList<>();
        itemsWithNull.add(null);

        writer.write(new Chunk<>(itemsWithNull));

        verify(exportStatisticRepository, never()).findByCountryAndProductCategoryAndPeriod(
            any(), any(), any(), any());
        verify(exportStatisticRepository, never()).save(any());
    }

    @Test
    @DisplayName("수입 데이터 포함 시 함께 업데이트")
    void write_withImportData_updatesImportFields() throws Exception {
        ExportStatistic existing = buildStatistic(BigDecimal.valueOf(1_000_000));

        ExportStatistic withImport = buildStatistic(BigDecimal.valueOf(1_200_000));
        withImport.updateImportData(
            Money.usd(BigDecimal.valueOf(300_000)),
            BigDecimal.valueOf(1000),
            BigDecimal.valueOf(900_000)
        );
        withImport.markAsCustomsApiData();

        when(exportStatisticRepository.findByCountryAndProductCategoryAndPeriod(any(), any(), any(), any()))
            .thenReturn(Optional.of(existing));
        when(exportStatisticRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        writer.write(new Chunk<>(List.of(withImport)));

        ArgumentCaptor<ExportStatistic> captor = ArgumentCaptor.forClass(ExportStatistic.class);
        verify(exportStatisticRepository).save(captor.capture());
        assertThat(captor.getValue().hasImportData()).isTrue();
        assertThat(captor.getValue().isCustomsApiData()).isTrue();
    }

    @Test
    @DisplayName("다건 처리 - INSERT + UPDATE 혼합")
    void write_multipleItems_processesAll() throws Exception {
        ExportStatistic insert = buildStatistic(BigDecimal.valueOf(1_000_000));
        ExportStatistic update = buildStatistic(BigDecimal.valueOf(2_000_000));
        ExportStatistic existing = buildStatistic(BigDecimal.valueOf(1_500_000));

        when(exportStatisticRepository.findByCountryAndProductCategoryAndPeriod(any(), any(), any(), any()))
            .thenReturn(Optional.empty())   // 첫 번째는 신규
            .thenReturn(Optional.of(existing)); // 두 번째는 기존
        when(exportStatisticRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        writer.write(new Chunk<>(List.of(insert, update)));

        verify(exportStatisticRepository, times(2)).save(any());
    }

    @Test
    @DisplayName("저장 실패 시 다른 항목 처리 계속")
    void write_whenSaveFails_continuesWithOtherItems() throws Exception {
        ExportStatistic item1 = buildStatistic(BigDecimal.valueOf(1_000_000));
        ExportStatistic item2 = buildStatistic(BigDecimal.valueOf(2_000_000));

        when(exportStatisticRepository.findByCountryAndProductCategoryAndPeriod(any(), any(), any(), any()))
            .thenReturn(Optional.empty());
        when(exportStatisticRepository.save(any()))
            .thenThrow(new RuntimeException("DB 오류")) // 첫 번째 실패
            .thenAnswer(i -> i.getArgument(0));         // 두 번째 성공

        writer.write(new Chunk<>(List.of(item1, item2)));

        // 두 번 save 시도됨 (첫 번째 실패해도 두 번째 실행됨)
        verify(exportStatisticRepository, times(2)).save(any());
    }

    private ExportStatistic buildStatistic(BigDecimal exportValue) {
        return ExportStatistic.create(
            worldCountry,
            productCategory,
            ExportPeriod.of(2023, 1),
            Money.usd(exportValue)
        );
    }
}
