package com.datastraw.roster.controller;

import com.datastraw.roster.dto.ApiDtos.*;
import com.datastraw.roster.model.*;
import com.datastraw.roster.model.enums.DayStatus;
import com.datastraw.roster.model.enums.LeaveStatus;
import com.datastraw.roster.repository.*;
import com.datastraw.roster.service.CalendarRuleEvaluator;
import com.datastraw.roster.service.RosterSchedulingService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/leaves")
public class LeaveController {

    private final LeaveRequestRepository leaveRepo;
    private final EmployeeRepository empRepo;
    private final AssignmentRepository assignRepo;
    private final RosterRepository rosterRepo;
    private final RosterEntryRepository entryRepo;
    private final RosterChangeLogRepository logRepo;
    private final RosterSchedulingService schedulingService;

    public LeaveController(
            LeaveRequestRepository leaveRepo,
            EmployeeRepository empRepo,
            AssignmentRepository assignRepo,
            RosterRepository rosterRepo,
            RosterEntryRepository entryRepo,
            RosterChangeLogRepository logRepo,
            RosterSchedulingService schedulingService
    ) {
        this.leaveRepo = leaveRepo;
        this.empRepo = empRepo;
        this.assignRepo = assignRepo;
        this.rosterRepo = rosterRepo;
        this.entryRepo = entryRepo;
        this.logRepo = logRepo;
        this.schedulingService = schedulingService;
    }

    @GetMapping
    public List<LeaveRequestDto> listLeaves() {
        Map<Long, List<String>> brandsByEmp = assignRepo.findByActiveTrue().stream()
                .collect(Collectors.groupingBy(
                        a -> a.getEmployee().getId(),
                        Collectors.mapping(a -> a.getBrand().getCode(), Collectors.collectingAndThen(
                                Collectors.toSet(), s -> s.stream().sorted().toList()
                        ))
                ));
        return leaveRepo.findAllByOrderByStartDateDesc().stream()
                .map(l -> new LeaveRequestDto(
                        l.getId(), l.getEmployee().getId(), l.getEmployee().getEmployeeCode(),
                        l.getEmployee().getFullName(), l.getEmployee().getPod().getName(),
                        l.getStartDate(), l.getEndDate(), l.getLeaveType(), l.getStatus(),
                        l.getReason(), l.getCreatedAt(),
                        brandsByEmp.getOrDefault(l.getEmployee().getId(), List.of())
                )).toList();
    }

    @GetMapping("/simulate-impact")
    public LeaveImpactResponseDto simulateImpact(
            @RequestParam Long employeeId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) Long rosterId
    ) {
        return schedulingService.simulateLeaveImpact(employeeId, startDate, endDate, rosterId);
    }

    @PostMapping
    @Transactional
    public LeaveRequestDto createLeave(@RequestBody LeaveCreateRequest req) {
        if (req.endDate().isBefore(req.startDate())) {
            throw new IllegalArgumentException("End date cannot be before start date.");
        }
        Employee emp = empRepo.findById(req.employeeId())
                .orElseThrow(() -> new IllegalArgumentException("Employee not found: " + req.employeeId()));

        LeaveRequest lr = new LeaveRequest();
        lr.setEmployee(emp);
        lr.setStartDate(req.startDate());
        lr.setEndDate(req.endDate());
        lr.setLeaveType(req.leaveType());
        lr.setStatus(req.status() != null ? req.status() : LeaveStatus.APPROVED);
        lr.setReason(req.reason());
        lr = leaveRepo.save(lr);

        if (req.applyToRoster() && lr.getStatus() == LeaveStatus.APPROVED) {
            applyLeaveToExistingRosters(lr, CalendarRuleEvaluator.toDayStatus(lr.getLeaveType()));
        }

        List<String> brands = assignRepo.findByEmployeeIdAndActiveTrue(emp.getId()).stream()
                .map(a -> a.getBrand().getCode()).distinct().sorted().toList();

        return new LeaveRequestDto(
                lr.getId(), emp.getId(), emp.getEmployeeCode(), emp.getFullName(),
                emp.getPod().getName(), lr.getStartDate(), lr.getEndDate(),
                lr.getLeaveType(), lr.getStatus(), lr.getReason(), lr.getCreatedAt(), brands
        );
    }

    @PatchMapping("/{id}/status")
    @Transactional
    public LeaveRequestDto updateStatus(@PathVariable Long id, @RequestParam LeaveStatus status) {
        LeaveRequest lr = leaveRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Leave request not found: " + id));
        LeaveStatus prev = lr.getStatus();
        lr.setStatus(status);
        lr = leaveRepo.save(lr);

        if (status == LeaveStatus.APPROVED && prev != LeaveStatus.APPROVED) {
            applyLeaveToExistingRosters(lr, CalendarRuleEvaluator.toDayStatus(lr.getLeaveType()));
        } else if (status == LeaveStatus.REJECTED && prev == LeaveStatus.APPROVED) {
            applyLeaveToExistingRosters(lr, DayStatus.WORKING);
        }

        List<String> brands = assignRepo.findByEmployeeIdAndActiveTrue(lr.getEmployee().getId()).stream()
                .map(a -> a.getBrand().getCode()).distinct().sorted().toList();
        return new LeaveRequestDto(
                lr.getId(), lr.getEmployee().getId(), lr.getEmployee().getEmployeeCode(),
                lr.getEmployee().getFullName(), lr.getEmployee().getPod().getName(),
                lr.getStartDate(), lr.getEndDate(), lr.getLeaveType(), lr.getStatus(),
                lr.getReason(), lr.getCreatedAt(), brands
        );
    }

    @DeleteMapping("/{id}")
    @Transactional
    public void deleteLeave(@PathVariable Long id) {
        LeaveRequest lr = leaveRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Leave request not found: " + id));
        if (lr.getStatus() == LeaveStatus.APPROVED) {
            applyLeaveToExistingRosters(lr, DayStatus.WORKING);
        }
        leaveRepo.delete(lr);
    }

    private void applyLeaveToExistingRosters(LeaveRequest lr, DayStatus statusToSet) {
        Set<YearMonth> affectedMonths = new HashSet<>();
        for (LocalDate d = lr.getStartDate(); !d.isAfter(lr.getEndDate()); d = d.plusDays(1)) {
            affectedMonths.add(YearMonth.from(d));
        }

        for (YearMonth ym : affectedMonths) {
            rosterRepo.findByYearAndMonth(ym.getYear(), ym.getMonthValue()).ifPresent(roster -> {
                int prevConflicts = roster.getMandatoryConflictCount();
                LocalDate from = lr.getStartDate().isBefore(ym.atDay(1)) ? ym.atDay(1) : lr.getStartDate();
                LocalDate to = lr.getEndDate().isAfter(ym.atEndOfMonth()) ? ym.atEndOfMonth() : lr.getEndDate();
                for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
                    Optional<RosterEntry> opt = entryRepo.findByRosterIdAndEmployeeIdAndEntryDate(
                            roster.getId(), lr.getEmployee().getId(), d
                    );
                    RosterEntry e = opt.orElseGet(() -> {
                        RosterEntry ne = new RosterEntry();
                        ne.setRoster(roster);
                        ne.setEmployee(lr.getEmployee());
                        ne.setShiftType(lr.getEmployee().getShiftType());
                        return ne;
                    });
                    e.setEntryDate(d);
                    e.setStatus(statusToSet);
                    e.setManualOverride(false);
                    e.setOverrideNote(lr.getReason());
                    entryRepo.save(e);
                }
                entryRepo.flush();
                schedulingService.revalidateRoster(roster.getId());
                Roster refreshed = rosterRepo.findById(roster.getId()).orElse(roster);
                logRepo.save(new RosterChangeLog(
                        refreshed,
                        "LEAVE_UPDATED",
                        lr.getEmployee().getFullName() + " " + lr.getLeaveType() + " (" + from + " to " + to + ") → " + statusToSet,
                        "Mandatory conflicts: " + prevConflicts + " → " + refreshed.getMandatoryConflictCount()
                ));
            });
        }
    }
}
