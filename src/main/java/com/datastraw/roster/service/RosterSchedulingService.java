package com.datastraw.roster.service;

import com.datastraw.roster.dto.ApiDtos.*;
import com.datastraw.roster.model.*;
import com.datastraw.roster.model.enums.*;
import com.datastraw.roster.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class RosterSchedulingService {

    private final PodRepository podRepo;
    private final EmployeeRepository employeeRepo;
    private final BrandRepository brandRepo;
    private final ProcessTypeRepository processRepo;
    private final BrandProcessRuleRepository ruleRepo;
    private final AssignmentRepository assignmentRepo;
    private final PublicHolidayRepository holidayRepo;
    private final LeaveRequestRepository leaveRepo;
    private final RosterRepository rosterRepo;
    private final RosterEntryRepository entryRepo;
    private final RosterConflictRepository conflictRepo;
    private final RosterChangeLogRepository logRepo;

    public RosterSchedulingService(
            PodRepository podRepo,
            EmployeeRepository employeeRepo,
            BrandRepository brandRepo,
            ProcessTypeRepository processRepo,
            BrandProcessRuleRepository ruleRepo,
            AssignmentRepository assignmentRepo,
            PublicHolidayRepository holidayRepo,
            LeaveRequestRepository leaveRepo,
            RosterRepository rosterRepo,
            RosterEntryRepository entryRepo,
            RosterConflictRepository conflictRepo,
            RosterChangeLogRepository logRepo
    ) {
        this.podRepo = podRepo;
        this.employeeRepo = employeeRepo;
        this.brandRepo = brandRepo;
        this.processRepo = processRepo;
        this.ruleRepo = ruleRepo;
        this.assignmentRepo = assignmentRepo;
        this.holidayRepo = holidayRepo;
        this.leaveRepo = leaveRepo;
        this.rosterRepo = rosterRepo;
        this.entryRepo = entryRepo;
        this.conflictRepo = conflictRepo;
        this.logRepo = logRepo;
    }

    @Transactional
    public Roster generateRoster(int year, int month, boolean preserveOverrides) {
        YearMonth ym = YearMonth.of(year, month);
        LocalDate start = ym.atDay(1);
        LocalDate end = ym.atEndOfMonth();
        List<LocalDate> dates = buildDates(start, end);

        Roster roster = rosterRepo.findByYearAndMonth(year, month).orElseGet(Roster::new);
        roster.setYear(year);
        roster.setMonth(month);
        roster.setName(ym.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH) + " " + year);
        roster.setGeneratedAt(LocalDateTime.now());
        if (roster.getStatus() == null) {
            roster.setStatus(RosterStatus.DRAFT);
        }
        roster = rosterRepo.save(roster);

        // Preserve manual overrides if requested
        Map<String, RosterEntry> preservedOverrides = new HashMap<>();
        if (preserveOverrides && roster.getId() != null) {
            for (RosterEntry existing : entryRepo.findByRosterIdOrderByEntryDateAsc(roster.getId())) {
                if (existing.isManualOverride()) {
                    preservedOverrides.put(key(existing.getEmployee().getId(), existing.getEntryDate()), existing);
                }
            }
        }

        // Snapshot existing state we need to retain before wipe
        record OverrideSnapshot(DayStatus status, ShiftType shiftType, String note, Long coverBrandId, Long coverProcessId) {}
        Map<String, OverrideSnapshot> overrideSnapshots = new HashMap<>();
        for (Map.Entry<String, RosterEntry> e : preservedOverrides.entrySet()) {
            RosterEntry re = e.getValue();
            overrideSnapshots.put(e.getKey(), new OverrideSnapshot(
                    re.getStatus(), re.getShiftType(), re.getOverrideNote(),
                    re.getCoveringForBrandId(), re.getCoveringForProcessId()
            ));
        }

        entryRepo.deleteByRosterId(roster.getId());
        entryRepo.flush();

        List<Employee> employees = employeeRepo.findByActiveTrueOrderByEmployeeCodeAsc();
        List<BrandProcessRule> rules = ruleRepo.findByActiveTrue();
        List<Assignment> assignments = assignmentRepo.findByActiveTrue();
        Set<LocalDate> holidays = holidayRepo.findByHolidayDateBetweenOrderByHolidayDateAsc(start, end)
                .stream().map(PublicHoliday::getHolidayDate).collect(Collectors.toSet());
        List<LeaveRequest> approvedLeaves = leaveRepo.findOverlapping(LeaveStatus.APPROVED, start, end);

        Map<Long, List<Assignment>> assignmentsByEmp = assignments.stream()
                .collect(Collectors.groupingBy(a -> a.getEmployee().getId()));
        Map<String, List<Assignment>> assignmentsByBrandProcess = assignments.stream()
                .collect(Collectors.groupingBy(a -> bpKey(a.getBrand().getId(), a.getProcessType().getId())));
        Map<String, BrandProcessRule> ruleByBrandProcess = rules.stream()
                .collect(Collectors.toMap(r -> bpKey(r.getBrand().getId(), r.getProcessType().getId()), r -> r, (a, b) -> a));

        Map<Long, Map<LocalDate, DayStatus>> leaveMap = buildLeaveMap(approvedLeaves, start, end);

        // Determine smart weekly off days per employee (staggering shared-process teams!)
        Map<Long, Set<DayOfWeek>> assignedWeeklyOffs = computeWeeklyOffPlan(
                employees, assignmentsByEmp, assignmentsByBrandProcess, ruleByBrandProcess
        );

        List<RosterEntry> newEntries = new ArrayList<>();
        for (Employee emp : employees) {
            List<Assignment> empAssignments = assignmentsByEmp.getOrDefault(emp.getId(), List.of());
            Set<DayOfWeek> weeklyOffDays = assignedWeeklyOffs.getOrDefault(emp.getId(), Set.of(DayOfWeek.SUNDAY));
            Map<LocalDate, DayStatus> empLeaves = leaveMap.getOrDefault(emp.getId(), Map.of());

            for (LocalDate date : dates) {
                String k = key(emp.getId(), date);
                RosterEntry entry = new RosterEntry();
                entry.setRoster(roster);
                entry.setEmployee(emp);
                entry.setEntryDate(date);
                entry.setShiftType(emp.getShiftType());

                if (preserveOverrides && overrideSnapshots.containsKey(k)) {
                    OverrideSnapshot snap = overrideSnapshots.get(k);
                    entry.setStatus(snap.status());
                    entry.setShiftType(snap.shiftType());
                    entry.setManualOverride(true);
                    entry.setOverrideNote(snap.note());
                    entry.setCoveringForBrandId(snap.coverBrandId());
                    entry.setCoveringForProcessId(snap.coverProcessId());
                    newEntries.add(entry);
                    continue;
                }

                // 1. Approved leaves & comp-offs take highest precedence (employee unavailable)
                if (empLeaves.containsKey(date)) {
                    entry.setStatus(empLeaves.get(date));
                    newEntries.add(entry);
                    continue;
                }

                boolean isHoliday = holidays.contains(date);

                // 2. Public holiday check based on the brand/process calendars assigned to this employee
                if (isHoliday) {
                    boolean mustWorkHoliday = empAssignments.stream().anyMatch(a -> {
                        BrandProcessRule rule = ruleByBrandProcess.get(bpKey(a.getBrand().getId(), a.getProcessType().getId()));
                        return rule != null && CalendarRuleEvaluator.isOperatingDay(rule, date, holidays)
                                && CalendarRuleEvaluator.requiredStaff(rule, date, holidays) > 0;
                    });
                    if (!mustWorkHoliday) {
                        entry.setStatus(DayStatus.PUBLIC_HOLIDAY);
                        newEntries.add(entry);
                        continue;
                    }
                }

                // 3. Weekly off check (respecting staggered off plan + mandatory solo-brand rules)
                if (weeklyOffDays.contains(date.getDayOfWeek())) {
                    // For single-resource 365-day brands, we keep the employee working ONLY if there is
                    // no backup assigned and the rule mandates coverage on this weekday; otherwise assign WO
                    // and flag transparently if preferred day couldn't be granted.
                    boolean soloMandatoryDay = isSoloMandatoryDay(emp, date, holidays, empAssignments, assignmentsByBrandProcess, ruleByBrandProcess);
                    if (soloMandatoryDay && emp.getWeeklyOffCount() >= 1) {
                        // Give WO only if they are a solo resource on a NON-mandatory day; on mandatory
                        // 365-day solo coverage days, schedule WORKING so the client isn't silently left blind,
                        // and record a conflict/preference notice during validation!
                        entry.setStatus(DayStatus.WORKING);
                    } else {
                        entry.setStatus(DayStatus.WEEKLY_OFF);
                    }
                    newEntries.add(entry);
                    continue;
                }

                entry.setStatus(DayStatus.WORKING);
                newEntries.add(entry);
            }
        }

        entryRepo.saveAll(newEntries);
        entryRepo.flush();

        validateRosterInternal(roster, dates, employees, rules, assignments, holidays);

        logRepo.save(new RosterChangeLog(
                roster,
                "ROSTER_GENERATED",
                "Generated roster for " + roster.getName() + (preserveOverrides ? " (preserved manual overrides)" : " (fresh schedule)"),
                roster.getMandatoryConflictCount() + " mandatory conflicts, " + roster.getPreferenceConflictCount() + " preference notices."
        ));

        return rosterRepo.save(roster);
    }

    /**
     * Staggers weekly offs across multi-employee teams sharing the same brand/process,
     * while honoring employee preferences whenever coverage permits.
     */
    private Map<Long, Set<DayOfWeek>> computeWeeklyOffPlan(
            List<Employee> employees,
            Map<Long, List<Assignment>> assignmentsByEmp,
            Map<String, List<Assignment>> assignmentsByBrandProcess,
            Map<String, BrandProcessRule> ruleByBrandProcess
    ) {
        Map<Long, Set<DayOfWeek>> plan = new HashMap<>();
        // Track how many employees assigned to a (brand,process) are already off on a given day
        Map<String, Map<DayOfWeek, Integer>> offCountPerBp = new HashMap<>();

        // Order employees: multi-employee team members first, preferring employees with explicit preference
        List<Employee> ordered = new ArrayList<>(employees);
        ordered.sort(Comparator.comparingInt(e -> assignmentsByEmp.getOrDefault(e.getId(), List.of()).size()));

        DayOfWeek[] rotationOrder = {
                DayOfWeek.SUNDAY, DayOfWeek.SATURDAY, DayOfWeek.TUESDAY,
                DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.MONDAY, DayOfWeek.FRIDAY
        };

        for (Employee emp : ordered) {
            int needed = Math.max(1, Math.min(2, emp.getWeeklyOffCount()));
            List<Assignment> empAsg = assignmentsByEmp.getOrDefault(emp.getId(), List.of());

            // Check if all assigned brands are closed on Sunday
            boolean allClosedSunday = !empAsg.isEmpty() && empAsg.stream().allMatch(a -> {
                BrandProcessRule r = ruleByBrandProcess.get(bpKey(a.getBrand().getId(), a.getProcessType().getId()));
                return r == null || r.getOperatingCalendar() == OperatingCalendar.MON_TO_SAT_NO_HOLIDAYS
                        || r.getOperatingCalendar() == OperatingCalendar.MON_TO_FRI_NO_HOLIDAYS;
            });

            List<DayOfWeek> candidateDays = new ArrayList<>();
            if (allClosedSunday) {
                candidateDays.add(DayOfWeek.SUNDAY);
            }
            if (emp.getPreferredWeeklyOff() != null && !candidateDays.contains(emp.getPreferredWeeklyOff())) {
                candidateDays.add(emp.getPreferredWeeklyOff());
            }
            if (emp.getSecondaryWeeklyOff() != null && !candidateDays.contains(emp.getSecondaryWeeklyOff())) {
                candidateDays.add(emp.getSecondaryWeeklyOff());
            }
            for (DayOfWeek d : rotationOrder) {
                if (!candidateDays.contains(d)) {
                    candidateDays.add(d);
                }
            }

            Set<DayOfWeek> chosen = new LinkedHashSet<>();
            // Pick days that keep shared (brand, process) teams above minimum staffing
            for (DayOfWeek candidate : candidateDays) {
                if (chosen.size() >= needed) break;
                boolean violatesTeamMin = false;
                for (Assignment a : empAsg) {
                    String bpk = bpKey(a.getBrand().getId(), a.getProcessType().getId());
                    BrandProcessRule rule = ruleByBrandProcess.get(bpk);
                    if (rule == null) continue;
                    int teamSize = assignmentsByBrandProcess.getOrDefault(bpk, List.of()).size();
                    if (teamSize <= 1) continue; // handled separately for solo brands

                    boolean operatesThatDay = candidate == DayOfWeek.SUNDAY
                            ? rule.getOperatingCalendar() == OperatingCalendar.ALWAYS_365 || rule.getOperatingCalendar() == OperatingCalendar.DAILY_NO_HOLIDAYS
                            : (candidate != DayOfWeek.SATURDAY || rule.getOperatingCalendar() != OperatingCalendar.MON_TO_FRI_NO_HOLIDAYS);

                    if (!operatesThatDay) continue;

                    int req = candidate == DayOfWeek.SUNDAY ? rule.getMinStaffSunday() : rule.getMinStaffWeekday();
                    int alreadyOff = offCountPerBp.getOrDefault(bpk, Map.of()).getOrDefault(candidate, 0);
                    if (teamSize - (alreadyOff + 1) < req) {
                        violatesTeamMin = true;
                        break;
                    }
                }
                if (!violatesTeamMin) {
                    chosen.add(candidate);
                }
            }

            // Fallback: ensure employee still gets preferred day if nothing fits cleanly
            for (DayOfWeek candidate : candidateDays) {
                if (chosen.size() >= needed) break;
                chosen.add(candidate);
            }

            plan.put(emp.getId(), chosen);
            for (Assignment a : empAsg) {
                String bpk = bpKey(a.getBrand().getId(), a.getProcessType().getId());
                Map<DayOfWeek, Integer> dayMap = offCountPerBp.computeIfAbsent(bpk, k -> new EnumMap<>(DayOfWeek.class));
                for (DayOfWeek d : chosen) {
                    dayMap.merge(d, 1, Integer::sum);
                }
            }
        }
        return plan;
    }

    private boolean isSoloMandatoryDay(
            Employee emp,
            LocalDate date,
            Set<LocalDate> holidays,
            List<Assignment> empAssignments,
            Map<String, List<Assignment>> assignmentsByBrandProcess,
            Map<String, BrandProcessRule> ruleByBrandProcess
    ) {
        for (Assignment a : empAssignments) {
            String bpk = bpKey(a.getBrand().getId(), a.getProcessType().getId());
            BrandProcessRule rule = ruleByBrandProcess.get(bpk);
            if (rule == null) continue;
            int teamSize = assignmentsByBrandProcess.getOrDefault(bpk, List.of()).size();
            int required = CalendarRuleEvaluator.requiredStaff(rule, date, holidays);
            if (teamSize == 1 && required >= 1 && rule.getOperatingCalendar() == OperatingCalendar.ALWAYS_365) {
                return true;
            }
        }
        return false;
    }

    @Transactional
    public void revalidateRoster(Long rosterId) {
        Roster roster = rosterRepo.findById(rosterId)
                .orElseThrow(() -> new IllegalArgumentException("Roster not found: " + rosterId));
        YearMonth ym = YearMonth.of(roster.getYear(), roster.getMonth());
        LocalDate start = ym.atDay(1);
        LocalDate end = ym.atEndOfMonth();
        List<LocalDate> dates = buildDates(start, end);

        List<Employee> employees = employeeRepo.findByActiveTrueOrderByEmployeeCodeAsc();
        List<BrandProcessRule> rules = ruleRepo.findByActiveTrue();
        List<Assignment> assignments = assignmentRepo.findByActiveTrue();
        Set<LocalDate> holidays = holidayRepo.findByHolidayDateBetweenOrderByHolidayDateAsc(start, end)
                .stream().map(PublicHoliday::getHolidayDate).collect(Collectors.toSet());

        validateRosterInternal(roster, dates, employees, rules, assignments, holidays);
        rosterRepo.save(roster);
    }

    private void validateRosterInternal(
            Roster roster,
            List<LocalDate> dates,
            List<Employee> employees,
            List<BrandProcessRule> rules,
            List<Assignment> assignments,
            Set<LocalDate> holidays
    ) {
        conflictRepo.deleteByRosterId(roster.getId());
        conflictRepo.flush();

        List<RosterEntry> entries = entryRepo.findByRosterIdOrderByEntryDateAsc(roster.getId());
        Map<String, RosterEntry> entryMap = new HashMap<>();
        Map<String, List<RosterEntry>> backupCoverMap = new HashMap<>();
        for (RosterEntry e : entries) {
            entryMap.put(key(e.getEmployee().getId(), e.getEntryDate()), e);
            if (e.getStatus().isAvailableForWork() && e.getCoveringForBrandId() != null) {
                String ck = e.getEntryDate() + "|" + e.getCoveringForBrandId() + "|"
                        + (e.getCoveringForProcessId() == null ? "ALL" : e.getCoveringForProcessId());
                backupCoverMap.computeIfAbsent(ck, x -> new ArrayList<>()).add(e);
            }
        }

        Map<Long, Brand> activeBrands = brandRepo.findByActiveTrueOrderByNameAsc().stream()
                .collect(Collectors.toMap(Brand::getId, b -> b));
        Map<String, List<Assignment>> assignmentsByBp = assignments.stream()
                .collect(Collectors.groupingBy(a -> bpKey(a.getBrand().getId(), a.getProcessType().getId())));
        Map<Long, Set<Long>> brandsPerEmployee = new HashMap<>();
        Map<Long, List<Assignment>> assignmentsByEmp = assignments.stream()
                .collect(Collectors.groupingBy(a -> a.getEmployee().getId()));
        Map<Long, Set<Long>> employeesPerBrand = new HashMap<>();
        for (Assignment a : assignments) {
            brandsPerEmployee.computeIfAbsent(a.getEmployee().getId(), x -> new HashSet<>()).add(a.getBrand().getId());
            employeesPerBrand.computeIfAbsent(a.getBrand().getId(), x -> new HashSet<>()).add(a.getEmployee().getId());
        }

        List<RosterConflict> conflicts = new ArrayList<>();

        // 1. Validate every (brand, process, date) coverage rule
        for (BrandProcessRule rule : rules) {
            Brand brand = rule.getBrand();
            if (!brand.isActive() || !activeBrands.containsKey(brand.getId())) continue;
            ProcessType proc = rule.getProcessType();
            String bpk = bpKey(brand.getId(), proc.getId());
            List<Assignment> bpAssignments = assignmentsByBp.getOrDefault(bpk, List.of());
            boolean isSingleResourceBrand = employeesPerBrand.getOrDefault(brand.getId(), Set.of()).size() <= 1;

            for (LocalDate date : dates) {
                int required = CalendarRuleEvaluator.requiredStaff(rule, date, holidays);
                if (required <= 0) continue;

                Set<Long> workingIds = new HashSet<>();
                List<Employee> unavailable = new ArrayList<>();
                for (Assignment a : bpAssignments) {
                    if (!a.getEmployee().isActive()) continue;
                    RosterEntry re = entryMap.get(key(a.getEmployee().getId(), date));
                    if (re != null && re.getStatus().isAvailableForWork()) {
                        workingIds.add(a.getEmployee().getId());
                    } else {
                        unavailable.add(a.getEmployee());
                    }
                }

                // Include manual backup covers assigned for this brand/process/day
                String ckSpecific = date + "|" + brand.getId() + "|" + proc.getId();
                String ckAll = date + "|" + brand.getId() + "|ALL";
                for (RosterEntry cover : backupCoverMap.getOrDefault(ckSpecific, List.of())) {
                    workingIds.add(cover.getEmployee().getId());
                }
                for (RosterEntry cover : backupCoverMap.getOrDefault(ckAll, List.of())) {
                    workingIds.add(cover.getEmployee().getId());
                }

                int available = workingIds.size();
                if (available < required) {
                    RosterConflict c = new RosterConflict();
                    c.setRoster(roster);
                    c.setConflictDate(date);
                    c.setSeverity(ConflictSeverity.MANDATORY);
                    c.setBrand(brand);
                    c.setProcessType(proc);
                    c.setRequiredCount(required);
                    c.setAvailableCount(available);

                    if (!unavailable.isEmpty()) {
                        c.setEmployee(unavailable.get(0));
                    }

                    if (available == 0) {
                        c.setConflictType(isSingleResourceBrand ? ConflictType.SINGLE_RESOURCE_RISK : ConflictType.NO_COVERAGE);
                        String reasonDetail = bpAssignments.isEmpty()
                                ? "No employees are assigned to this process."
                                : unavailable.stream()
                                .map(e -> {
                                    RosterEntry re = entryMap.get(key(e.getId(), date));
                                    return e.getFullName() + " (" + (re == null ? "Unscheduled" : re.getStatus().getLabel()) + ")";
                                }).collect(Collectors.joining(", ")) + " unavailable.";
                        c.setMessage((isSingleResourceBrand ? "[Solo Brand] " : "")
                                + brand.getName() + " – " + proc.getCode() + " has 0/" + required
                                + " coverage on " + date + ". " + reasonDetail);
                        c.setSuggestedResolution(isSingleResourceBrand
                                ? "Assign a backup employee from " + brand.getPod().getName() + " or swap the employee's off day."
                                : "Reassign a peer covering " + proc.getCode() + " or reschedule weekly off/leave.");
                    } else {
                        c.setConflictType(ConflictType.UNDERSTAFFED);
                        c.setMessage(brand.getName() + " – " + proc.getCode() + " is understaffed ("
                                + available + "/" + required + ") on " + date + ".");
                        c.setSuggestedResolution("Adjust staggered weekly off or assign a temporary backup covering " + proc.getCode() + ".");
                    }
                    conflicts.add(c);
                }
            }
        }

        // 2. Shift mismatch check (incompatible shifts on same active day) & multi-brand impact
        for (Employee emp : employees) {
            List<Assignment> empAsg = assignmentsByEmp.getOrDefault(emp.getId(), List.of());
            Set<ShiftType> shifts = empAsg.stream().map(Assignment::getShiftType).collect(Collectors.toSet());
            boolean hasShiftMismatch = false;
            ShiftType first = null, second = null;
            for (ShiftType s1 : shifts) {
                for (ShiftType s2 : shifts) {
                    if (s1.isIncompatibleWith(s2)) {
                        hasShiftMismatch = true;
                        first = s1;
                        second = s2;
                        break;
                    }
                }
                if (hasShiftMismatch) break;
            }
            if (hasShiftMismatch) {
                LocalDate firstWorking = dates.stream()
                        .filter(d -> {
                            RosterEntry re = entryMap.get(key(emp.getId(), d));
                            return re != null && re.getStatus().isAvailableForWork();
                        }).findFirst().orElse(dates.get(0));
                RosterConflict c = new RosterConflict();
                c.setRoster(roster);
                c.setConflictDate(firstWorking);
                c.setSeverity(ConflictSeverity.MANDATORY);
                c.setConflictType(ConflictType.SHIFT_MISMATCH);
                c.setEmployee(emp);
                c.setRequiredCount(1);
                c.setAvailableCount(0);
                c.setMessage(emp.getFullName() + " is assigned incompatible shifts (" + first + " & " + second + ") across brands.");
                c.setSuggestedResolution("Align shift types in Assignments or reassign one brand to another employee.");
                conflicts.add(c);
            }

            // Multi-brand impact notice when an employee serving 2+ brands is off/on leave
            Set<Long> empBrands = brandsPerEmployee.getOrDefault(emp.getId(), Set.of());
            if (empBrands.size() >= 2) {
                for (LocalDate date : dates) {
                    RosterEntry re = entryMap.get(key(emp.getId(), date));
                    if (re != null && CalendarRuleEvaluator.isLeaveStatus(re.getStatus())) {
                        String names = empBrands.stream()
                                .map(id -> activeBrands.containsKey(id) ? activeBrands.get(id).getCode() : "")
                                .filter(s -> !s.isEmpty()).sorted().collect(Collectors.joining(", "));
                        RosterConflict c = new RosterConflict();
                        c.setRoster(roster);
                        c.setConflictDate(date);
                        c.setSeverity(ConflictSeverity.PREFERENCE);
                        c.setConflictType(ConflictType.MULTI_BRAND_IMPACT);
                        c.setEmployee(emp);
                        c.setRequiredCount(empBrands.size());
                        c.setAvailableCount(0);
                        c.setMessage(emp.getFullName() + " (" + re.getStatus().getLabel() + ") impacts " + empBrands.size() + " brands: " + names + ".");
                        c.setSuggestedResolution("Verify backup coverage across all affected brands: " + names + ".");
                        conflicts.add(c);
                    }
                }
            }

            // Soft preference check: preferred weekly off day not granted during the month
            if (emp.getPreferredWeeklyOff() != null) {
                boolean anyPrefGranted = false;
                LocalDate sampleMissed = null;
                int prefOccurrences = 0;
                for (LocalDate date : dates) {
                    if (date.getDayOfWeek() == emp.getPreferredWeeklyOff()) {
                        prefOccurrences++;
                        RosterEntry re = entryMap.get(key(emp.getId(), date));
                        if (re != null && re.getStatus() == DayStatus.WEEKLY_OFF) {
                            anyPrefGranted = true;
                        } else if (sampleMissed == null) {
                            sampleMissed = date;
                        }
                    }
                }
                if (prefOccurrences > 0 && !anyPrefGranted && sampleMissed != null) {
                    RosterConflict c = new RosterConflict();
                    c.setRoster(roster);
                    c.setConflictDate(sampleMissed);
                    c.setSeverity(ConflictSeverity.PREFERENCE);
                    c.setConflictType(ConflictType.PREFERENCE_VIOLATED);
                    c.setEmployee(emp);
                    c.setRequiredCount(1);
                    c.setAvailableCount(0);
                    c.setMessage(emp.getFullName() + "'s preferred weekly off (" + emp.getPreferredWeeklyOff()
                            + ") was overridden to satisfy mandatory client coverage.");
                    c.setSuggestedResolution("Consider adding a backup or rotating weekly off once coverage allows.");
                    conflicts.add(c);
                }
            }
        }

        conflictRepo.saveAll(conflicts);
        int mandatory = (int) conflicts.stream().filter(c -> c.getSeverity() == ConflictSeverity.MANDATORY).count();
        int preference = (int) conflicts.stream().filter(c -> c.getSeverity() == ConflictSeverity.PREFERENCE).count();
        roster.setMandatoryConflictCount(mandatory);
        roster.setPreferenceConflictCount(preference);
    }

    @Transactional
    public RosterEntryDto updateRosterEntry(Long rosterId, RosterEntryUpdateRequest req) {
        Roster roster = rosterRepo.findById(rosterId)
                .orElseThrow(() -> new IllegalArgumentException("Roster not found: " + rosterId));
        Employee emp = employeeRepo.findById(req.employeeId())
                .orElseThrow(() -> new IllegalArgumentException("Employee not found: " + req.employeeId()));

        RosterEntry entry = entryRepo.findByRosterIdAndEmployeeIdAndEntryDate(rosterId, emp.getId(), req.entryDate())
                .orElseGet(() -> {
                    RosterEntry e = new RosterEntry();
                    e.setRoster(roster);
                    e.setEmployee(emp);
                    e.setEntryDate(req.entryDate());
                    return e;
                });

        DayStatus oldStatus = entry.getStatus();
        entry.setStatus(req.status());
        if (req.shiftType() != null) entry.setShiftType(req.shiftType());
        entry.setManualOverride(true);
        entry.setOverrideNote(req.overrideNote() != null ? req.overrideNote() : "Manual override by Ops Manager");
        entry.setCoveringForBrandId(req.coveringForBrandId());
        entry.setCoveringForProcessId(req.coveringForProcessId());
        entry = entryRepo.save(entry);
        entryRepo.flush();

        int prevMandatory = roster.getMandatoryConflictCount();
        revalidateRoster(rosterId);
        Roster refreshed = rosterRepo.findById(rosterId).orElse(roster);

        logRepo.save(new RosterChangeLog(
                refreshed,
                "MANUAL_EDIT",
                emp.getFullName() + " on " + req.entryDate() + ": " + oldStatus + " → " + req.status()
                        + (req.overrideNote() != null && !req.overrideNote().isBlank() ? " (" + req.overrideNote() + ")" : ""),
                "Mandatory conflicts: " + prevMandatory + " → " + refreshed.getMandatoryConflictCount()
        ));

        return toEntryDto(entry, Set.of());
    }

    @Transactional
    public RosterDetailDto applyBackupCover(Long rosterId, ApplyBackupRequest req) {
        Roster roster = rosterRepo.findById(rosterId)
                .orElseThrow(() -> new IllegalArgumentException("Roster not found: " + rosterId));
        Employee backup = employeeRepo.findById(req.backupEmployeeId())
                .orElseThrow(() -> new IllegalArgumentException("Backup employee not found"));
        Brand brand = brandRepo.findById(req.brandId())
                .orElseThrow(() -> new IllegalArgumentException("Brand not found"));
        ProcessType proc = req.processTypeId() != null ? processRepo.findById(req.processTypeId()).orElse(null) : null;

        RosterEntry entry = entryRepo.findByRosterIdAndEmployeeIdAndEntryDate(rosterId, backup.getId(), req.date())
                .orElseGet(() -> {
                    RosterEntry e = new RosterEntry();
                    e.setRoster(roster);
                    e.setEmployee(backup);
                    e.setEntryDate(req.date());
                    return e;
                });

        entry.setStatus(DayStatus.WORKING);
        entry.setShiftType(backup.getShiftType());
        entry.setManualOverride(true);
        entry.setCoveringForBrandId(brand.getId());
        entry.setCoveringForProcessId(proc != null ? proc.getId() : null);
        entry.setOverrideNote(req.note() != null && !req.note().isBlank()
                ? req.note()
                : "Backup cover for " + brand.getCode() + (proc != null ? " (" + proc.getCode() + ")" : ""));
        entryRepo.save(entry);
        entryRepo.flush();

        int prev = roster.getMandatoryConflictCount();
        revalidateRoster(rosterId);
        Roster refreshed = rosterRepo.findById(rosterId).orElse(roster);

        logRepo.save(new RosterChangeLog(
                refreshed,
                "BACKUP_ASSIGNED",
                backup.getFullName() + " assigned as backup cover for " + brand.getName()
                        + (proc != null ? " (" + proc.getCode() + ")" : "") + " on " + req.date(),
                "Mandatory conflicts: " + prev + " → " + refreshed.getMandatoryConflictCount()
        ));

        return getRosterDetail(rosterId);
    }

    @Transactional
    public RosterSummaryDto publishRoster(Long rosterId) {
        Roster roster = rosterRepo.findById(rosterId)
                .orElseThrow(() -> new IllegalArgumentException("Roster not found: " + rosterId));
        revalidateRoster(rosterId);
        roster.setStatus(RosterStatus.PUBLISHED);
        roster.setPublishedAt(LocalDateTime.now());
        rosterRepo.save(roster);
        logRepo.save(new RosterChangeLog(
                roster,
                "ROSTER_PUBLISHED",
                "Published roster for " + roster.getName(),
                roster.getMandatoryConflictCount() == 0
                        ? "Published cleanly with zero mandatory conflicts."
                        : "Published with " + roster.getMandatoryConflictCount() + " acknowledged mandatory conflicts."
        ));
        return buildSummary(roster);
    }

    @Transactional(readOnly = true)
    public LeaveImpactResponseDto simulateLeaveImpact(
            Long employeeId, LocalDate startDate, LocalDate endDate, Long rosterId
    ) {
        Employee emp = employeeRepo.findById(employeeId)
                .orElseThrow(() -> new IllegalArgumentException("Employee not found: " + employeeId));

        if (endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("End date cannot be before start date.");
        }

        Roster roster = rosterId != null
                ? rosterRepo.findById(rosterId).orElse(null)
                : rosterRepo.findByYearAndMonth(startDate.getYear(), startDate.getMonthValue()).orElse(null);

        List<Assignment> allAssignments = assignmentRepo.findByActiveTrue();
        List<Assignment> empAssignments = allAssignments.stream()
                .filter(a -> a.getEmployee().getId().equals(employeeId)).toList();
        List<BrandProcessRule> rules = ruleRepo.findByActiveTrue();
        Map<String, BrandProcessRule> ruleMap = rules.stream()
                .collect(Collectors.toMap(r -> bpKey(r.getBrand().getId(), r.getProcessType().getId()), r -> r, (a, b) -> a));
        Map<String, List<Assignment>> bpAssignments = allAssignments.stream()
                .collect(Collectors.groupingBy(a -> bpKey(a.getBrand().getId(), a.getProcessType().getId())));
        Map<Long, Set<Long>> employeesPerBrand = new HashMap<>();
        for (Assignment a : allAssignments) {
            employeesPerBrand.computeIfAbsent(a.getBrand().getId(), x -> new HashSet<>()).add(a.getEmployee().getId());
        }

        Set<LocalDate> holidays = holidayRepo.findByHolidayDateBetweenOrderByHolidayDateAsc(startDate, endDate)
                .stream().map(PublicHoliday::getHolidayDate).collect(Collectors.toSet());

        Map<String, RosterEntry> entryMap = new HashMap<>();
        if (roster != null) {
            for (RosterEntry e : entryRepo.findByRosterIdOrderByEntryDateAsc(roster.getId())) {
                entryMap.put(key(e.getEmployee().getId(), e.getEntryDate()), e);
            }
        }

        List<Employee> allEmployees = employeeRepo.findByActiveTrueOrderByEmployeeCodeAsc();

        List<LeaveImpactItemDto> items = new ArrayList<>();
        Set<Long> impactedBrandIds = new HashSet<>();
        int gapSlots = 0;
        int coveredSlots = 0;

        for (LocalDate d = startDate; !d.isAfter(endDate); d = d.plusDays(1)) {
            for (Assignment a : empAssignments) {
                Brand brand = a.getBrand();
                ProcessType proc = a.getProcessType();
                String bpk = bpKey(brand.getId(), proc.getId());
                BrandProcessRule rule = ruleMap.get(bpk);
                if (rule == null) continue;
                int req = CalendarRuleEvaluator.requiredStaff(rule, d, holidays);
                if (req <= 0) continue;

                impactedBrandIds.add(brand.getId());
                List<Assignment> team = bpAssignments.getOrDefault(bpk, List.of());
                boolean isSolo = employeesPerBrand.getOrDefault(brand.getId(), Set.of()).size() <= 1;

                int before = 0;
                int after = 0;
                List<String> remainingNames = new ArrayList<>();
                for (Assignment member : team) {
                    boolean works;
                    if (roster != null && entryMap.containsKey(key(member.getEmployee().getId(), d))) {
                        works = entryMap.get(key(member.getEmployee().getId(), d)).getStatus().isAvailableForWork();
                    } else {
                        works = true;
                    }
                    if (works) {
                        before++;
                        if (!member.getEmployee().getId().equals(employeeId)) {
                            after++;
                            remainingNames.add(member.getEmployee().getFullName());
                        }
                    }
                }

                boolean createsGap = after < req;
                List<BackupCandidateDto> backups = List.of();
                if (createsGap) {
                    gapSlots++;
                    backups = findBackupCandidates(brand, proc, d, employeeId, allEmployees, allAssignments, entryMap);
                } else {
                    coveredSlots++;
                }

                items.add(new LeaveImpactItemDto(
                        d, brand.getId(), brand.getName(), brand.getCode(),
                        proc.getId(), proc.getCode(), isSolo, req, before, after,
                        createsGap, remainingNames, backups
                ));
            }
        }

        boolean safe = gapSlots == 0;
        String summary;
        if (items.isEmpty()) {
            summary = emp.getFullName() + " has no mandatory operating slots during " + startDate + " to " + endDate + ".";
        } else if (safe) {
            summary = "Safe to approve: remaining team members maintain required coverage across all "
                    + coveredSlots + " operating slot(s) for " + impactedBrandIds.size() + " brand(s).";
        } else {
            summary = "Approval creates " + gapSlots + " coverage gap(s) across "
                    + impactedBrandIds.size() + " brand(s). Review recommended backups below before approving.";
        }

        return new LeaveImpactResponseDto(
                emp.getId(), emp.getFullName(), emp.getEmployeeCode(), emp.getPod().getName(),
                startDate, endDate, impactedBrandIds.size(), gapSlots, coveredSlots, safe, summary, items
        );
    }

    @Transactional(readOnly = true)
    public RosterDetailDto getRosterDetail(Long rosterId) {
        Roster roster = rosterRepo.findById(rosterId)
                .orElseThrow(() -> new IllegalArgumentException("Roster not found: " + rosterId));
        return buildRosterDetail(roster);
    }

    @Transactional(readOnly = true)
    public RosterDetailDto getRosterDetailByMonth(int year, int month) {
        Roster roster = rosterRepo.findByYearAndMonth(year, month)
                .orElseThrow(() -> new IllegalArgumentException("No roster generated yet for " + year + "-" + month));
        return buildRosterDetail(roster);
    }

    private RosterDetailDto buildRosterDetail(Roster roster) {
        YearMonth ym = YearMonth.of(roster.getYear(), roster.getMonth());
        LocalDate start = ym.atDay(1);
        LocalDate end = ym.atEndOfMonth();
        List<LocalDate> dates = buildDates(start, end);

        List<PublicHolidayDto> holidays = holidayRepo.findByHolidayDateBetweenOrderByHolidayDateAsc(start, end)
                .stream().map(h -> new PublicHolidayDto(h.getId(), h.getHolidayDate(), h.getName(), h.getHolidayType(), h.getYear()))
                .toList();
        Set<LocalDate> holidayDates = holidays.stream().map(PublicHolidayDto::holidayDate).collect(Collectors.toSet());

        List<Employee> employees = employeeRepo.findByActiveTrueOrderByEmployeeCodeAsc();
        List<Brand> brands = brandRepo.findByActiveTrueOrderByNameAsc();
        List<ProcessType> processes = processRepo.findAll();
        List<BrandProcessRule> rules = ruleRepo.findByActiveTrue();
        List<Assignment> assignments = assignmentRepo.findByActiveTrue();
        List<RosterEntry> entries = entryRepo.findByRosterIdOrderByEntryDateAsc(roster.getId());
        List<RosterConflict> conflicts = conflictRepo.findByRosterIdOrderByConflictDateAscSeverityAsc(roster.getId());

        Map<Long, String> empNameMap = employees.stream().collect(Collectors.toMap(Employee::getId, Employee::getFullName));
        Map<Long, List<Assignment>> assignmentsByEmp = assignments.stream()
                .collect(Collectors.groupingBy(a -> a.getEmployee().getId()));
        Map<String, List<Assignment>> assignmentsByBp = assignments.stream()
                .collect(Collectors.groupingBy(a -> bpKey(a.getBrand().getId(), a.getProcessType().getId())));
        Map<Long, Set<Long>> employeesPerBrand = new HashMap<>();
        for (Assignment a : assignments) {
            employeesPerBrand.computeIfAbsent(a.getBrand().getId(), x -> new HashSet<>()).add(a.getEmployee().getId());
        }

        Map<String, RosterEntry> entryMap = new HashMap<>();
        Map<String, List<RosterEntry>> backupCoverMap = new HashMap<>();
        for (RosterEntry e : entries) {
            entryMap.put(key(e.getEmployee().getId(), e.getEntryDate()), e);
            if (e.getStatus().isAvailableForWork() && e.getCoveringForBrandId() != null) {
                String ck = e.getEntryDate() + "|" + e.getCoveringForBrandId() + "|"
                        + (e.getCoveringForProcessId() == null ? "ALL" : e.getCoveringForProcessId());
                backupCoverMap.computeIfAbsent(ck, x -> new ArrayList<>()).add(e);
            }
        }

        // Pods DTOs
        Map<Long, Long> brandCountByPod = brands.stream().collect(Collectors.groupingBy(b -> b.getPod().getId(), Collectors.counting()));
        Map<Long, Long> empCountByPod = employees.stream().collect(Collectors.groupingBy(e -> e.getPod().getId(), Collectors.counting()));
        List<PodDto> podDtos = podRepo.findAll().stream()
                .map(p -> new PodDto(
                        p.getId(), p.getName(), p.getDescription(), p.getLeadEmployeeId(),
                        p.getLeadEmployeeId() != null ? empNameMap.getOrDefault(p.getLeadEmployeeId(), "—") : "—",
                        p.getColor(),
                        empCountByPod.getOrDefault(p.getId(), 0L).intValue(),
                        brandCountByPod.getOrDefault(p.getId(), 0L).intValue()
                )).toList();

        // Employees DTOs
        List<EmployeeDto> empDtos = employees.stream().map(e -> {
            List<Assignment> ea = assignmentsByEmp.getOrDefault(e.getId(), List.of());
            List<String> brandCodes = ea.stream().map(a -> a.getBrand().getCode()).distinct().sorted().toList();
            List<String> processCodes = ea.stream().map(a -> a.getProcessType().getCode()).distinct().sorted().toList();
            return new EmployeeDto(
                    e.getId(), e.getEmployeeCode(), e.getFullName(), e.getEmail(), e.getRole(),
                    e.getPod().getId(), e.getPod().getName(),
                    e.getPreferredWeeklyOff(), e.getSecondaryWeeklyOff(), e.getWeeklyOffCount(),
                    e.getShiftType(), e.getSkills(), e.isActive(),
                    brandCodes.size(), brandCodes, processCodes
            );
        }).toList();

        // Mark entries with mandatory conflict
        Set<String> conflictEntryKeys = new HashSet<>();
        for (RosterConflict c : conflicts) {
            if (c.getSeverity() == ConflictSeverity.MANDATORY && c.getEmployee() != null) {
                conflictEntryKeys.add(key(c.getEmployee().getId(), c.getConflictDate()));
            }
        }

        List<RosterEntryDto> entryDtos = entries.stream()
                .map(e -> toEntryDto(e, conflictEntryKeys))
                .toList();

        // Conflict DTOs with ranked backup recommendations
        List<RosterConflictDto> conflictDtos = conflicts.stream().map(c -> {
            List<BackupCandidateDto> backups = List.of();
            if (c.getSeverity() == ConflictSeverity.MANDATORY
                    && c.getBrand() != null && c.getProcessType() != null
                    && c.getConflictType() != ConflictType.SHIFT_MISMATCH) {
                Long excludeEmpId = c.getEmployee() != null ? c.getEmployee().getId() : null;
                backups = findBackupCandidates(c.getBrand(), c.getProcessType(), c.getConflictDate(),
                        excludeEmpId, employees, assignments, entryMap);
            }
            return new RosterConflictDto(
                    c.getId(), c.getConflictDate(), c.getSeverity(), c.getConflictType(),
                    c.getBrand() != null ? c.getBrand().getId() : null,
                    c.getBrand() != null ? c.getBrand().getName() : null,
                    c.getBrand() != null ? c.getBrand().getCode() : null,
                    c.getProcessType() != null ? c.getProcessType().getId() : null,
                    c.getProcessType() != null ? c.getProcessType().getCode() : null,
                    c.getProcessType() != null ? c.getProcessType().getName() : null,
                    c.getEmployee() != null ? c.getEmployee().getId() : null,
                    c.getEmployee() != null ? c.getEmployee().getFullName() : null,
                    c.getRequiredCount(), c.getAvailableCount(),
                    c.getMessage(), c.getSuggestedResolution(), backups
            );
        }).toList();

        // Brand-Process Coverage matrix + totals
        int totalRequiredSlots = 0;
        int totalCoveredSlots = 0;
        List<BrandProcessCoverageRowDto> brandRows = new ArrayList<>();
        Map<Long, List<BrandProcessRule>> rulesByProcess = rules.stream()
                .collect(Collectors.groupingBy(r -> r.getProcessType().getId()));

        for (BrandProcessRule rule : rules) {
            Brand b = rule.getBrand();
            if (!b.isActive()) continue;
            ProcessType pt = rule.getProcessType();
            String bpk = bpKey(b.getId(), pt.getId());
            List<Assignment> bpAsg = assignmentsByBp.getOrDefault(bpk, List.of());
            boolean isSolo = employeesPerBrand.getOrDefault(b.getId(), Set.of()).size() <= 1;
            List<String> assignedNames = bpAsg.stream().map(a -> a.getEmployee().getFullName()).distinct().toList();

            List<DayCoverageCellDto> dayCells = new ArrayList<>();
            int gapDays = 0;
            for (LocalDate date : dates) {
                boolean isHoliday = holidayDates.contains(date);
                boolean operating = CalendarRuleEvaluator.isOperatingDay(rule, date, holidayDates);
                int required = CalendarRuleEvaluator.requiredStaff(rule, date, holidayDates);

                Set<String> workingNames = new LinkedHashSet<>();
                List<String> unavailNames = new ArrayList<>();
                for (Assignment a : bpAsg) {
                    RosterEntry re = entryMap.get(key(a.getEmployee().getId(), date));
                    if (re != null && re.getStatus().isAvailableForWork()) {
                        workingNames.add(a.getEmployee().getFullName());
                    } else {
                        unavailNames.add(a.getEmployee().getFullName() + " (" + (re == null ? "—" : re.getStatus().getShortCode()) + ")");
                    }
                }
                for (RosterEntry cover : backupCoverMap.getOrDefault(date + "|" + b.getId() + "|" + pt.getId(), List.of())) {
                    workingNames.add(cover.getEmployee().getFullName() + " [Backup]");
                }
                for (RosterEntry cover : backupCoverMap.getOrDefault(date + "|" + b.getId() + "|ALL", List.of())) {
                    workingNames.add(cover.getEmployee().getFullName() + " [Backup]");
                }

                int avail = workingNames.size();
                boolean met = !operating || avail >= required;
                if (operating && required > 0) {
                    totalRequiredSlots++;
                    if (met) {
                        totalCoveredSlots++;
                    } else {
                        gapDays++;
                    }
                }
                dayCells.add(new DayCoverageCellDto(
                        date, operating, isHoliday, required, avail, met,
                        new ArrayList<>(workingNames), unavailNames
                ));
            }
            brandRows.add(new BrandProcessCoverageRowDto(
                    b.getId(), b.getName(), b.getCode(), b.getPod().getId(), b.getPod().getName(),
                    isSolo, pt.getId(), pt.getCode(), pt.getName(), pt.getColor(),
                    rule.getOperatingCalendar(), assignedNames, dayCells, gapDays
            ));
        }
        brandRows.sort(Comparator.comparing(BrandProcessCoverageRowDto::brandName).thenComparing(BrandProcessCoverageRowDto::processCode));

        // Process-wise view
        List<ProcessViewRowDto> processRows = new ArrayList<>();
        for (ProcessType pt : processes) {
            List<BrandProcessRule> pRules = rulesByProcess.getOrDefault(pt.getId(), List.of());
            int empCount = (int) assignments.stream()
                    .filter(a -> a.getProcessType().getId().equals(pt.getId()))
                    .map(a -> a.getEmployee().getId()).distinct().count();
            List<ProcessDaySummaryDto> daySummaries = new ArrayList<>();
            for (int i = 0; i < dates.size(); i++) {
                LocalDate date = dates.get(i);
                int reqSum = 0, availSum = 0, brandsOp = 0, brandsCov = 0, gaps = 0;
                for (BrandProcessCoverageRowDto row : brandRows) {
                    if (!row.processTypeId().equals(pt.getId())) continue;
                    DayCoverageCellDto cell = row.days().get(i);
                    if (cell.operatingDay()) {
                        brandsOp++;
                        reqSum += cell.requiredCount();
                        availSum += cell.availableCount();
                        if (cell.met()) brandsCov++; else gaps++;
                    }
                }
                daySummaries.add(new ProcessDaySummaryDto(date, reqSum, availSum, brandsCov, brandsOp, gaps));
            }
            processRows.add(new ProcessViewRowDto(
                    pt.getId(), pt.getCode(), pt.getName(), pt.getColor(), pRules.size(), empCount, daySummaries
            ));
        }

        int singleCount = 0;
        int multiCount = 0;
        for (Brand b : brands) {
            if (employeesPerBrand.getOrDefault(b.getId(), Set.of()).size() <= 1) singleCount++;
            else multiCount++;
        }
        double coveragePct = totalRequiredSlots == 0 ? 100.0 : Math.round((totalCoveredSlots * 1000.0) / totalRequiredSlots) / 10.0;

        RosterSummaryDto summary = new RosterSummaryDto(
                roster.getId(), roster.getYear(), roster.getMonth(), roster.getName(),
                roster.getStatus(), roster.getGeneratedAt(), roster.getPublishedAt(),
                roster.getMandatoryConflictCount(), roster.getPreferenceConflictCount(),
                employees.size(), brands.size(), singleCount, multiCount,
                coveragePct, totalRequiredSlots, totalCoveredSlots
        );

        List<ChangeLogDto> logs = logRepo.findByRosterIdOrderByCreatedAtDesc(roster.getId()).stream()
                .limit(25)
                .map(l -> new ChangeLogDto(l.getId(), roster.getId(), l.getAction(), l.getDescription(), l.getImpactSummary(), l.getCreatedAt()))
                .toList();

        return new RosterDetailDto(summary, dates, holidays, podDtos, empDtos, entryDtos, conflictDtos, brandRows, processRows, logs);
    }

    @Transactional(readOnly = true)
    public RosterSummaryDto buildSummary(Roster roster) {
        RosterDetailDto detail = buildRosterDetail(roster);
        return detail.summary();
    }

    @Transactional(readOnly = true)
    public DashboardOverviewDto getDashboardOverview(Long rosterId) {
        RosterDetailDto detail = getRosterDetail(rosterId);
        Map<Long, List<BrandProcessCoverageRowDto>> rowsByPod = detail.brandCoverage().stream()
                .collect(Collectors.groupingBy(BrandProcessCoverageRowDto::podId));

        List<PodCoverageStatDto> podStats = detail.pods().stream().map(p -> {
            List<BrandProcessCoverageRowDto> podRows = rowsByPod.getOrDefault(p.id(), List.of());
            int totalReq = 0, totalMet = 0;
            Set<Long> soloIds = new HashSet<>();
            for (BrandProcessCoverageRowDto r : podRows) {
                if (r.singleResourceBrand()) soloIds.add(r.brandId());
                for (DayCoverageCellDto d : r.days()) {
                    if (d.operatingDay() && d.requiredCount() > 0) {
                        totalReq++;
                        if (d.met()) totalMet++;
                    }
                }
            }
            int podConflicts = (int) detail.conflicts().stream()
                    .filter(c -> c.severity() == ConflictSeverity.MANDATORY && c.brandId() != null)
                    .filter(c -> podRows.stream().anyMatch(r -> r.brandId().equals(c.brandId())))
                    .count();
            double pct = totalReq == 0 ? 100.0 : Math.round((totalMet * 1000.0) / totalReq) / 10.0;
            return new PodCoverageStatDto(
                    p.id(), p.name(), p.leadEmployeeName(), p.color(),
                    p.employeeCount(), p.brandCount(), soloIds.size(), podConflicts, pct
            );
        }).toList();

        List<RosterConflictDto> topConflicts = detail.conflicts().stream()
                .filter(c -> c.severity() == ConflictSeverity.MANDATORY)
                .limit(8).toList();

        List<LeaveRequest> leaves = leaveRepo.findAllByOrderByStartDateDesc();
        int pending = (int) leaves.stream().filter(l -> l.getStatus() == LeaveStatus.PENDING).count();
        int approved = (int) leaves.stream().filter(l -> l.getStatus() == LeaveStatus.APPROVED).count();

        return new DashboardOverviewDto(detail.summary(), podStats, topConflicts, detail.changeLogs(), pending, approved);
    }

    @Transactional(readOnly = true)
    public String exportRosterCsv(Long rosterId) {
        RosterDetailDto detail = getRosterDetail(rosterId);
        StringBuilder sb = new StringBuilder();
        sb.append("Employee Code,Employee Name,Pod,Preferred Off,Shift");
        for (LocalDate d : detail.dates()) {
            sb.append(",").append(d.toString());
        }
        sb.append("\n");

        Map<String, RosterEntryDto> map = new HashMap<>();
        for (RosterEntryDto e : detail.entries()) {
            map.put(key(e.employeeId(), e.entryDate()), e);
        }

        for (EmployeeDto emp : detail.employees()) {
            sb.append(csv(emp.employeeCode())).append(",")
                    .append(csv(emp.fullName())).append(",")
                    .append(csv(emp.podName())).append(",")
                    .append(csv(emp.preferredWeeklyOff() != null ? emp.preferredWeeklyOff().name() : "")).append(",")
                    .append(csv(emp.shiftType().name()));
            for (LocalDate d : detail.dates()) {
                RosterEntryDto re = map.get(key(emp.id(), d));
                sb.append(",").append(re != null ? re.status().getShortCode() : "");
            }
            sb.append("\n");
        }
        return sb.toString();
    }

    private List<BackupCandidateDto> findBackupCandidates(
            Brand brand,
            ProcessType processType,
            LocalDate date,
            Long excludeEmployeeId,
            List<Employee> allEmployees,
            List<Assignment> allAssignments,
            Map<String, RosterEntry> entryMap
    ) {
        Map<Long, Set<String>> processesByEmp = new HashMap<>();
        Map<Long, Set<Long>> brandsByEmp = new HashMap<>();
        for (Assignment a : allAssignments) {
            processesByEmp.computeIfAbsent(a.getEmployee().getId(), x -> new HashSet<>())
                    .add(a.getProcessType().getCode().toUpperCase(Locale.ROOT));
            brandsByEmp.computeIfAbsent(a.getEmployee().getId(), x -> new HashSet<>())
                    .add(a.getBrand().getId());
        }

        String targetProcCode = processType.getCode().toUpperCase(Locale.ROOT);
        List<BackupCandidateDto> candidates = new ArrayList<>();

        for (Employee e : allEmployees) {
            if (!e.isActive()) continue;
            if (excludeEmployeeId != null && e.getId().equals(excludeEmployeeId)) continue;
            if (brandsByEmp.getOrDefault(e.getId(), Set.of()).contains(brand.getId())) continue;

            RosterEntry re = entryMap.get(key(e.getId(), date));
            DayStatus status = re != null ? re.getStatus() : DayStatus.WORKING;
            // Never suggest someone on approved leave/sick leave
            if (CalendarRuleEvaluator.isLeaveStatus(status)) continue;

            boolean samePod = e.getPod().getId().equals(brand.getPod().getId());
            boolean hasSkill = processesByEmp.getOrDefault(e.getId(), Set.of()).contains(targetProcCode)
                    || (e.getSkills() != null && e.getSkills().toUpperCase(Locale.ROOT).contains(targetProcCode));
            int brandLoad = brandsByEmp.getOrDefault(e.getId(), Set.of()).size();

            int score = 0;
            List<String> reasons = new ArrayList<>();
            if (samePod) { score += 35; reasons.add("Same pod"); }
            if (hasSkill) { score += 40; reasons.add(targetProcCode + " trained"); }
            if (status == DayStatus.WORKING) { score += 15; reasons.add("On shift"); }
            else if (status == DayStatus.WEEKLY_OFF) { score += 5; reasons.add("Can swap WO"); }
            if (brandLoad <= 1) { score += 10; reasons.add("Light load"); }

            candidates.add(new BackupCandidateDto(
                    e.getId(), e.getEmployeeCode(), e.getFullName(), e.getPod().getName(),
                    samePod, hasSkill, status, brandLoad, score, String.join(" · ", reasons)
            ));
        }

        candidates.sort(Comparator.comparingInt(BackupCandidateDto::score).reversed()
                .thenComparingInt(BackupCandidateDto::activeBrandLoad));
        return candidates.stream().limit(4).toList();
    }

    private Map<Long, Map<LocalDate, DayStatus>> buildLeaveMap(List<LeaveRequest> leaves, LocalDate start, LocalDate end) {
        Map<Long, Map<LocalDate, DayStatus>> map = new HashMap<>();
        for (LeaveRequest l : leaves) {
            LocalDate from = l.getStartDate().isBefore(start) ? start : l.getStartDate();
            LocalDate to = l.getEndDate().isAfter(end) ? end : l.getEndDate();
            DayStatus status = CalendarRuleEvaluator.toDayStatus(l.getLeaveType());
            Map<LocalDate, DayStatus> empMap = map.computeIfAbsent(l.getEmployee().getId(), x -> new HashMap<>());
            for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
                empMap.put(d, status);
            }
        }
        return map;
    }

    private RosterEntryDto toEntryDto(RosterEntry e, Set<String> conflictEntryKeys) {
        return new RosterEntryDto(
                e.getId(),
                e.getEmployee().getId(),
                e.getEmployee().getEmployeeCode(),
                e.getEmployee().getFullName(),
                e.getEmployee().getPod().getId(),
                e.getEmployee().getPod().getName(),
                e.getEntryDate(),
                e.getStatus(),
                e.getShiftType(),
                e.isManualOverride(),
                e.getOverrideNote(),
                e.getCoveringForBrandId(),
                e.getCoveringForProcessId(),
                conflictEntryKeys.contains(key(e.getEmployee().getId(), e.getEntryDate()))
        );
    }

    private List<LocalDate> buildDates(LocalDate start, LocalDate end) {
        List<LocalDate> list = new ArrayList<>();
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            list.add(d);
        }
        return list;
    }

    private static String key(Long empId, LocalDate date) {
        return empId + "|" + date;
    }

    private static String bpKey(Long brandId, Long processTypeId) {
        return brandId + "|" + processTypeId;
    }

    private static String csv(String v) {
        if (v == null) return "";
        if (v.contains(",") || v.contains("\"") || v.contains("\n")) {
            return "\"" + v.replace("\"", "\"\"") + "\"";
        }
        return v;
    }
}
