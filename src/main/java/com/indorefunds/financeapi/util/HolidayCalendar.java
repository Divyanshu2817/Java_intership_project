package com.indorefunds.financeapi.util;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.MonthDay;
import java.util.Set;

/** Simplified Indian banking calendar used to shift EMI due dates. */
public final class HolidayCalendar {
    /** Republic Day, Labour Day, Independence Day, Gandhi Jayanti, Christmas. */
    private static final Set<MonthDay> FIXED = Set.of(
            MonthDay.of(1, 26), MonthDay.of(5, 1), MonthDay.of(8, 15), MonthDay.of(10, 2), MonthDay.of(12, 25));

    private HolidayCalendar() {}

    public static boolean isHoliday(LocalDate d) {
        DayOfWeek w = d.getDayOfWeek();
        if (w == DayOfWeek.SUNDAY) return true;
        if (w == DayOfWeek.SATURDAY) {
            int nth = (d.getDayOfMonth() - 1) / 7 + 1;
            if (nth == 2 || nth == 4) return true; // banks close on 2nd and 4th Saturday
        }
        return FIXED.contains(MonthDay.from(d));
    }

    public static LocalDate nextBusinessDay(LocalDate d) {
        LocalDate x = d;
        while (isHoliday(x)) x = x.plusDays(1);
        return x;
    }
}
