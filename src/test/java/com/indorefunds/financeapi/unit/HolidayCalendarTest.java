package com.indorefunds.financeapi.unit;

import com.indorefunds.financeapi.util.HolidayCalendar;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class HolidayCalendarTest {

    @Test
    void sundayMovesToMonday() {
        assertThat(HolidayCalendar.nextBusinessDay(LocalDate.of(2026, 12, 6))).isEqualTo(LocalDate.of(2026, 12, 7));
    }

    @Test
    void republicDayMovesToNextWorkingDay() {
        assertThat(HolidayCalendar.nextBusinessDay(LocalDate.of(2026, 1, 26))).isEqualTo(LocalDate.of(2026, 1, 27));
    }

    @Test
    void secondAndFourthSaturdayAreHolidaysButFirstIsNot() {
        assertThat(HolidayCalendar.isHoliday(LocalDate.of(2026, 12, 5))).isFalse();  // 1st Saturday
        assertThat(HolidayCalendar.isHoliday(LocalDate.of(2026, 12, 12))).isTrue();  // 2nd Saturday
        assertThat(HolidayCalendar.isHoliday(LocalDate.of(2026, 12, 19))).isFalse(); // 3rd Saturday
        assertThat(HolidayCalendar.isHoliday(LocalDate.of(2026, 12, 26))).isTrue();  // 4th Saturday
    }

    @Test
    void chainOfHolidaysSkipsAllOfThem() {
        // Fri 25 Dec (Christmas) + 4th Saturday + Sunday -> Monday 28 Dec
        assertThat(HolidayCalendar.nextBusinessDay(LocalDate.of(2026, 12, 25))).isEqualTo(LocalDate.of(2026, 12, 28));
    }

    @Test
    void ordinaryWeekdayIsUnchanged() {
        LocalDate d = LocalDate.of(2026, 12, 9);
        assertThat(HolidayCalendar.nextBusinessDay(d)).isEqualTo(d);
    }
}
