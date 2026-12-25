package com.indorefunds.financeapi.unit;

import com.indorefunds.financeapi.domain.StockSplit;
import com.indorefunds.financeapi.util.SplitAdjuster;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SplitAdjusterTest {

    private StockSplit split(LocalDate date, String ratio) {
        StockSplit s = new StockSplit();
        s.setEffectiveDate(date);
        s.setRatio(new BigDecimal(ratio));
        return s;
    }

    @Test
    void priceBeforeSplitIsDividedByRatio() {
        List<StockSplit> splits = List.of(split(LocalDate.of(2024, 6, 1), "5"));
        assertThat(SplitAdjuster.adjust(new BigDecimal("1000"), LocalDate.of(2024, 5, 31), splits)).isEqualByComparingTo("200");
    }

    @Test
    void priceOnOrAfterSplitIsUnchanged() {
        List<StockSplit> splits = List.of(split(LocalDate.of(2024, 6, 1), "5"));
        assertThat(SplitAdjuster.adjust(new BigDecimal("200"), LocalDate.of(2024, 6, 1), splits)).isEqualByComparingTo("200");
    }

    @Test
    void multipleSplitsCompound() {
        List<StockSplit> splits = List.of(split(LocalDate.of(2023, 1, 1), "2"), split(LocalDate.of(2024, 1, 1), "5"));
        assertThat(SplitAdjuster.adjust(new BigDecimal("1000"), LocalDate.of(2022, 12, 31), splits)).isEqualByComparingTo("100");
        assertThat(SplitAdjuster.adjust(new BigDecimal("1000"), LocalDate.of(2023, 6, 1), splits)).isEqualByComparingTo("200");
    }

    @Test
    void noSplitsMeansNoChange() {
        assertThat(SplitAdjuster.adjust(new BigDecimal("123.4567"), LocalDate.of(2020, 1, 1), List.of())).isEqualByComparingTo("123.4567");
    }
}
