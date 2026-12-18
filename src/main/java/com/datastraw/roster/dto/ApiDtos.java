package com.datastraw.roster.dto;

import com.datastraw.roster.model.enums.*;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class ApiDtos {
    private ApiDtos() {}

    public record PodDto(
            Long id,
            String name,
            String description,
            Long leadEmployeeId,
            String leadEmployeeName,
            String color,
            int employeeCount,
            int brandCount
    ) {}

    public record PodRequest(
            String name,
            String description,
            Long leadEmployeeId,
            String color
    ) {}

    public record EmployeeDto(
            Long id,
            String employeeCode,
            String fullName,
            String email,
            EmployeeRole role,
            Long podId,
            String podName,
            DayOfWeek preferredWeeklyOff,
            DayOfWeek secondaryWeeklyOff,
            int weeklyOffCount,
            ShiftType shiftType,
            String skills,
            boolean active,
            int brandCount,
            List<String> brandCodes,
            List<String> processCodes
    ) {}

    public record EmployeeRequest(
            String employeeCode,
            String fullName,
            String email,
            EmployeeRole role,
            Long podId,
            DayOfWeek preferredWeeklyOff,
            DayOfWeek secondaryWeeklyOff,
            int weeklyOffCount,
            ShiftType shiftType,
            String skills,
            boolean active
    ) {}

    public record ProcessTypeDto(
            Long id,
            String code,
            String name,
            String description,
            String color,
            int brandCount,
            int employeeCount
    ) {}

    public record ProcessTypeRequest(
            String code,
            String name,
            String description,
            String color
    ) {}

    public record BrandProcessRuleDto(
            Long id,
            Long brandId,
            String brandName,
            String brandCode,
            Long processTypeId,
            String processCode,
            String processName,
            String processColor,
            OperatingCalendar operatingCalendar,
            int minStaffWeekday,
            int minStaffSunday,
            int minStaffHoliday,
            boolean active
    ) {}

    public record BrandProcessRuleRequest(
            Long brandId,
            Long processTypeId,
            OperatingCalendar operatingCalendar,
            int minStaffWeekday,
            int minStaffSunday,
            int minStaffHoliday,
            boolean active
    ) {}

    public record BrandDto(
            Long id,
            String name,
            String code,
            Long podId,
            String podName,
            BrandTier tier,
            boolean active,
            String notes,
            int assignedEmployeeCount,
            boolean singleResourceBrand,
            List<BrandProcessRuleDto> rules,
            List<AssignmentDto> assignments
    ) {}

    public record BrandRequest(
            String name,
            String code,
            Long podId,
            BrandTier tier,
            boolean active,
            String notes
    ) {}

    public record AssignmentDto(
            Long id,
            Long employeeId,
            String employeeCode,
            String employeeName,
            Long employeePodId,
            Long brandId,
            String brandName,
            String brandCode,
            Long processTypeId,
            String processCode,
            String processName,
            String processColor,
            boolean primaryAssignment,
            ShiftType shiftType,
            boolean active
    ) {}

    public record AssignmentRequest(
            Long employeeId,
            Long brandId,
            Long processTypeId,
            boolean primaryAssignment,
            ShiftType shiftType,
            boolean active
    ) {}

    public record PublicHolidayDto(
            Long id,
            LocalDate holidayDate,
            String name,
            String holidayType,
            int year
    ) {}

    public record PublicHolidayRequest(
            LocalDate holidayDate,
            String name,
            String holidayType
    ) {}

    public record LeaveRequestDto(
            Long id,
            Long employeeId,
            String employeeCode,
            String employeeName,
            String podName,
            LocalDate startDate,
            LocalDate endDate,
            LeaveType leaveType,
            LeaveStatus status,
            String reason,
            LocalDateTime createdAt,
            List<String> impactedBrands
    ) {}

    public record LeaveCreateRequest(
            Long employeeId,
            LocalDate startDate,
            LocalDate endDate,
            LeaveType leaveType,
            LeaveStatus status,
            String reason,
            boolean applyToRoster
    ) {}

    public record RosterSummaryDto(
            Long id,
            int year,
            int month,
            String name,
            RosterStatus status,
            LocalDateTime generatedAt,
            LocalDateTime publishedAt,
            int mandatoryConflictCount,
            int preferenceConflictCount,
            int totalEmployees,
            int totalBrands,
            int singleResourceBrands,
            int multiEmployeeBrands,
            double coveragePercent,
            int totalRequiredSlots,
            int coveredSlots
    ) {}

    public record RosterEntryDto(
            Long id,
            Long employeeId,
            String employeeCode,
            String employeeName,
            Long podId,
            String podName,
            LocalDate entryDate,
            DayStatus status,
            ShiftType shiftType,
            boolean manualOverride,
            String overrideNote,
            Long coveringForBrandId,
            Long coveringForProcessId,
            boolean hasConflict
    ) {}

    public record RosterEntryUpdateRequest(
            Long employeeId,
            LocalDate entryDate,
            DayStatus status,
            ShiftType shiftType,
            String overrideNote,
            Long coveringForBrandId,
            Long coveringForProcessId
    ) {}

    public record BackupCandidateDto(
            Long employeeId,
            String employeeCode,
            String fullName,
            String podName,
            boolean samePod,
            boolean hasProcessExperience,
            DayStatus currentStatus,
            int activeBrandLoad,
            int score,
            String reason
    ) {}

    public record RosterConflictDto(
            Long id,
            LocalDate conflictDate,
            ConflictSeverity severity,
            ConflictType conflictType,
            Long brandId,
            String brandName,
            String brandCode,
            Long processTypeId,
            String processCode,
            String processName,
            Long employeeId,
            String employeeName,
            int requiredCount,
            int availableCount,
            String message,
            String suggestedResolution,
            List<BackupCandidateDto> backupCandidates
    ) {}

    public record DayCoverageCellDto(
            LocalDate date,
            boolean operatingDay,
            boolean holiday,
            int requiredCount,
            int availableCount,
            boolean met,
            List<String> workingEmployeeNames,
            List<String> unavailableEmployeeNames
    ) {}

    public record BrandProcessCoverageRowDto(
            Long brandId,
            String brandName,
            String brandCode,
            Long podId,
            String podName,
            boolean singleResourceBrand,
            Long processTypeId,
            String processCode,
            String processName,
            String processColor,
            OperatingCalendar operatingCalendar,
            List<String> assignedEmployees,
            List<DayCoverageCellDto> days,
            int gapDays
    ) {}

    public record ProcessDaySummaryDto(
            LocalDate date,
            int requiredTotal,
            int availableTotal,
            int brandsCovered,
            int brandsOperating,
            int gapCount
    ) {}

    public record ProcessViewRowDto(
            Long processTypeId,
            String processCode,
            String processName,
            String processColor,
            int brandCount,
            int employeeCount,
            List<ProcessDaySummaryDto> days
    ) {}

    public record ChangeLogDto(
            Long id,
            Long rosterId,
            String action,
            String description,
            String impactSummary,
            LocalDateTime createdAt
    ) {}

    public record RosterDetailDto(
            RosterSummaryDto summary,
            List<LocalDate> dates,
            List<PublicHolidayDto> holidays,
            List<PodDto> pods,
            List<EmployeeDto> employees,
            List<RosterEntryDto> entries,
            List<RosterConflictDto> conflicts,
            List<BrandProcessCoverageRowDto> brandCoverage,
            List<ProcessViewRowDto> processCoverage,
            List<ChangeLogDto> changeLogs
    ) {}

    public record LeaveImpactItemDto(
            LocalDate date,
            Long brandId,
            String brandName,
            String brandCode,
            Long processTypeId,
            String processCode,
            boolean singleResourceBrand,
            int requiredCount,
            int availableBefore,
            int availableAfter,
            boolean createsGap,
            List<String> remainingEmployees,
            List<BackupCandidateDto> backupCandidates
    ) {}

    public record LeaveImpactResponseDto(
            Long employeeId,
            String employeeName,
            String employeeCode,
            String podName,
            LocalDate startDate,
            LocalDate endDate,
            int totalImpactedBrands,
            int totalGapSlots,
            int coveredByTeamSlots,
            boolean safeToApprove,
            String summary,
            List<LeaveImpactItemDto> items
    ) {}

    public record DashboardOverviewDto(
            RosterSummaryDto currentRoster,
            List<PodCoverageStatDto> podStats,
            List<RosterConflictDto> topConflicts,
            List<ChangeLogDto> recentLogs,
            int pendingLeaveCount,
            int approvedLeaveCount
    ) {}

    public record PodCoverageStatDto(
            Long podId,
            String podName,
            String leadName,
            String color,
            int employeeCount,
            int brandCount,
            int singleResourceBrands,
            int mandatoryConflicts,
            double coveragePercent
    ) {}

    public record GenerateRosterRequest(
            int year,
            int month,
            boolean preserveOverrides
    ) {}

    public record ApplyBackupRequest(
            Long backupEmployeeId,
            LocalDate date,
            Long brandId,
            Long processTypeId,
            String note
    ) {}
}
