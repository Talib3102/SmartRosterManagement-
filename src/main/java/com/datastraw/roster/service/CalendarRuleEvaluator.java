package com.datastraw.roster.service;

import com.datastraw.roster.model.BrandProcessRule;
import com.datastraw.roster.model.enums.DayStatus;
import com.datastraw.roster.model.enums.LeaveType;
import com.datastraw.roster.model.enums.OperatingCalendar;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Set;

/**
 * Pure deterministic helper for evaluating brand/process operating calendars
 * independently from an individual employee's working schedule.
 */
public final class CalendarRuleEvaluator {

    private CalendarRuleEvaluator() {}

    public static boolean isOperatingDay(OperatingCalendar calendar, LocalDate date, boolean isHoliday) {
        DayOfWeek dow = date.getDayOfWeek();
        return switch (calendar) {
            case ALWAYS_365 -> true;
            case DAILY_NO_HOLIDAYS -> !isHoliday;
            case MON_TO_SAT_NO_HOLIDAYS -> !isHoliday && dow != DayOfWeek.SUNDAY;
            case MON_TO_FRI_NO_HOLIDAYS -> !isHoliday && dow != DayOfWeek.SATURDAY && dow != DayOfWeek.SUNDAY;
        };
    }

    public static boolean isOperatingDay(BrandProcessRule rule, LocalDate date, Set<LocalDate> holidays) {
        return rule.isActive() && isOperatingDay(rule.getOperatingCalendar(), date, holidays.contains(date));
    }

    public static int requiredStaff(BrandProcessRule rule, LocalDate date, Set<LocalDate> holidays) {
        boolean isHoliday = holidays.contains(date);
        if (!isOperatingDay(rule, date, holidays)) {
            return 0;
        }
        if (isHoliday) {
            return Math.max(0, rule.getMinStaffHoliday());
        }
        if (date.getDayOfWeek() == DayOfWeek.SUNDAY) {
            return Math.max(0, rule.getMinStaffSunday());
        }
        return Math.max(0, rule.getMinStaffWeekday());
    }

    public static DayStatus toDayStatus(LeaveType leaveType) {
        return switch (leaveType) {
            case PLANNED_LEAVE -> DayStatus.PLANNED_LEAVE;
            case COMP_OFF -> DayStatus.COMP_OFF;
            case SICK_LEAVE -> DayStatus.SICK_LEAVE;
            case UNAVAILABLE -> DayStatus.UNAVAILABLE;
        };
    }

    public static boolean isLeaveStatus(DayStatus status) {
        return status == DayStatus.PLANNED_LEAVE
                || status == DayStatus.COMP_OFF
                || status == DayStatus.SICK_LEAVE
                || status == DayStatus.UNAVAILABLE;
    }
}
