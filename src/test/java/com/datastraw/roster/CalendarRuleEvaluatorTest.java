package com.datastraw.roster;

import com.datastraw.roster.model.BrandProcessRule;
import com.datastraw.roster.model.enums.DayStatus;
import com.datastraw.roster.model.enums.LeaveType;
import com.datastraw.roster.model.enums.OperatingCalendar;
import com.datastraw.roster.model.enums.ShiftType;
import com.datastraw.roster.service.CalendarRuleEvaluator;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class CalendarRuleEvaluatorTest {

    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 14);
    private static final LocalDate SATURDAY = LocalDate.of(2026, 12, 19);
    private static final LocalDate SUNDAY = LocalDate.of(2026, 12, 20);
    private static final LocalDate CHRISTMAS = LocalDate.of(2026, 12, 25);
    private static final Set<LocalDate> HOLIDAYS = Set.of(CHRISTMAS);

    @Test
    void always365OperatesOnSundaysAndHolidays() {
        assertTrue(CalendarRuleEvaluator.isOperatingDay(OperatingCalendar.ALWAYS_365, MONDAY, false));
        assertTrue(CalendarRuleEvaluator.isOperatingDay(OperatingCalendar.ALWAYS_365, SUNDAY, false));
        assertTrue(CalendarRuleEvaluator.isOperatingDay(OperatingCalendar.ALWAYS_365, CHRISTMAS, true));
    }

    @Test
    void dailyNoHolidaysSkipsPublicHolidaysOnly() {
        assertTrue(CalendarRuleEvaluator.isOperatingDay(OperatingCalendar.DAILY_NO_HOLIDAYS, SUNDAY, false));
        assertFalse(CalendarRuleEvaluator.isOperatingDay(OperatingCalendar.DAILY_NO_HOLIDAYS, CHRISTMAS, true));
    }

    @Test
    void monToSatSkipsSundaysAndHolidays() {
        assertTrue(CalendarRuleEvaluator.isOperatingDay(OperatingCalendar.MON_TO_SAT_NO_HOLIDAYS, SATURDAY, false));
        assertFalse(CalendarRuleEvaluator.isOperatingDay(OperatingCalendar.MON_TO_SAT_NO_HOLIDAYS, SUNDAY, false));
        assertFalse(CalendarRuleEvaluator.isOperatingDay(OperatingCalendar.MON_TO_SAT_NO_HOLIDAYS, CHRISTMAS, true));
    }

    @Test
    void monToFriSkipsWeekendsAndHolidays() {
        assertTrue(CalendarRuleEvaluator.isOperatingDay(OperatingCalendar.MON_TO_FRI_NO_HOLIDAYS, MONDAY, false));
        assertFalse(CalendarRuleEvaluator.isOperatingDay(OperatingCalendar.MON_TO_FRI_NO_HOLIDAYS, SATURDAY, false));
        assertFalse(CalendarRuleEvaluator.isOperatingDay(OperatingCalendar.MON_TO_FRI_NO_HOLIDAYS, SUNDAY, false));
        assertFalse(CalendarRuleEvaluator.isOperatingDay(OperatingCalendar.MON_TO_FRI_NO_HOLIDAYS, CHRISTMAS, true));
    }

    @Test
    void requiredStaffRespectsDayTypeAndActiveFlag() {
        BrandProcessRule rule = new BrandProcessRule();
        rule.setOperatingCalendar(OperatingCalendar.ALWAYS_365);
        rule.setMinStaffWeekday(2);
        rule.setMinStaffSunday(1);
        rule.setMinStaffHoliday(1);
        rule.setActive(true);

        assertEquals(2, CalendarRuleEvaluator.requiredStaff(rule, MONDAY, HOLIDAYS));
        assertEquals(1, CalendarRuleEvaluator.requiredStaff(rule, SUNDAY, HOLIDAYS));
        assertEquals(1, CalendarRuleEvaluator.requiredStaff(rule, CHRISTMAS, HOLIDAYS));

        rule.setActive(false);
        assertEquals(0, CalendarRuleEvaluator.requiredStaff(rule, MONDAY, HOLIDAYS));
    }

    @Test
    void detectsIncompatibleMorningAndEveningShifts() {
        assertTrue(ShiftType.MORNING.isIncompatibleWith(ShiftType.EVENING));
        assertTrue(ShiftType.EVENING.isIncompatibleWith(ShiftType.MORNING));
        assertFalse(ShiftType.MORNING.isIncompatibleWith(ShiftType.DAY));
        assertFalse(ShiftType.MORNING.isIncompatibleWith(ShiftType.ROTATIONAL));
        assertFalse(ShiftType.DAY.isIncompatibleWith(ShiftType.DAY));
    }

    @Test
    void mapsLeaveTypesToExpectedDayStatuses() {
        assertEquals(DayStatus.PLANNED_LEAVE, CalendarRuleEvaluator.toDayStatus(LeaveType.PLANNED_LEAVE));
        assertEquals(DayStatus.COMP_OFF, CalendarRuleEvaluator.toDayStatus(LeaveType.COMP_OFF));
        assertEquals(DayStatus.SICK_LEAVE, CalendarRuleEvaluator.toDayStatus(LeaveType.SICK_LEAVE));
        assertEquals(DayStatus.UNAVAILABLE, CalendarRuleEvaluator.toDayStatus(LeaveType.UNAVAILABLE));
    }
}
