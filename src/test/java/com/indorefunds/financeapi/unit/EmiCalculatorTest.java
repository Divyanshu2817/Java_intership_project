package com.indorefunds.financeapi.unit;

import com.indorefunds.financeapi.util.EmiCalculator;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

class EmiCalculatorTest {

    @Test
    void emiForFiveLakhTenPercentTwelveMonths() {
        BigDecimal emi = EmiCalculator.emi(new BigDecimal("500000"), new BigDecimal("10"), 12);
        assertThat(emi).isCloseTo(new BigDecimal("43958"), within(new BigDecimal("1.00")));
    }

    @Test
    void zeroInterestSplitsPrincipalEvenly() {
        BigDecimal emi = EmiCalculator.emi(new BigDecimal("12000"), BigDecimal.ZERO, 12);
        assertThat(emi).isEqualByComparingTo("1000.00");
    }

    @Test
    void totalPayableIsAlwaysMoreThanPrincipalWhenInterestIsPositive() {
        BigDecimal emi = EmiCalculator.emi(new BigDecimal("100000"), new BigDecimal("12"), 24);
        assertThat(emi.multiply(BigDecimal.valueOf(24))).isGreaterThan(new BigDecimal("100000"));
    }

    @Test
    void rejectsNonPositiveTenure() {
        assertThatThrownBy(() -> EmiCalculator.emi(new BigDecimal("1000"), BigDecimal.TEN, 0))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
