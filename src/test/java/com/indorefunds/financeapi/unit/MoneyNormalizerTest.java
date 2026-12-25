package com.indorefunds.financeapi.unit;

import com.indorefunds.financeapi.util.MoneyNormalizer;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MoneyNormalizerTest {

    @Test
    void lakhVariants() {
        assertThat(MoneyNormalizer.toRupees("5 lakh")).isEqualByComparingTo("500000");
        assertThat(MoneyNormalizer.toRupees("7.5L")).isEqualByComparingTo("750000");
        assertThat(MoneyNormalizer.toRupees("2 Lacs")).isEqualByComparingTo("200000");
    }

    @Test
    void croreVariants() {
        assertThat(MoneyNormalizer.toRupees("1.2 Cr")).isEqualByComparingTo("12000000");
        assertThat(MoneyNormalizer.toRupees("2,25,458 crore")).isEqualByComparingTo("2254580000000");
    }

    @Test
    void plainRupeesWithIndianGroupingAndPrefix() {
        assertThat(MoneyNormalizer.toRupees("250000")).isEqualByComparingTo("250000");
        assertThat(MoneyNormalizer.toRupees("Rs 12,00,000")).isEqualByComparingTo("1200000");
        assertThat(MoneyNormalizer.toRupees("\u20B91,25,000")).isEqualByComparingTo("125000");
        assertThat(MoneyNormalizer.toRupees("INR 99.50")).isEqualByComparingTo("99.50");
    }

    @Test
    void rejectsGarbage() {
        assertThatThrownBy(() -> MoneyNormalizer.toRupees("lots of money")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> MoneyNormalizer.toRupees(null)).isInstanceOf(IllegalArgumentException.class);
    }
}
