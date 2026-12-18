package com.datastraw.roster.controller;

import com.datastraw.roster.dto.ApiDtos.*;
import com.datastraw.roster.model.*;
import com.datastraw.roster.repository.*;
import com.datastraw.roster.service.RosterSchedulingService;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
public class MasterDataController {

    private final PodRepository podRepo;
    private final EmployeeRepository empRepo;
    private final ProcessTypeRepository procRepo;
    private final BrandRepository brandRepo;
    private final BrandProcessRuleRepository ruleRepo;
    private final AssignmentRepository assignRepo;
    private final PublicHolidayRepository holidayRepo;
    private final RosterRepository rosterRepo;
    private final RosterSchedulingService schedulingService;

    public MasterDataController(
            PodRepository podRepo,
            EmployeeRepository empRepo,
            ProcessTypeRepository procRepo,
            BrandRepository brandRepo,
            BrandProcessRuleRepository ruleRepo,
            AssignmentRepository assignRepo,
            PublicHolidayRepository holidayRepo,
            RosterRepository rosterRepo,
            RosterSchedulingService schedulingService
    ) {
        this.podRepo = podRepo;
        this.empRepo = empRepo;
        this.procRepo = procRepo;
        this.brandRepo = brandRepo;
        this.ruleRepo = ruleRepo;
        this.assignRepo = assignRepo;
        this.holidayRepo = holidayRepo;
        this.rosterRepo = rosterRepo;
        this.schedulingService = schedulingService;
    }

    // ---------- PODS ----------
    @GetMapping("/pods")
    public List<PodDto> listPods() {
        Map<Long, String> empNames = empRepo.findAll().stream()
                .collect(Collectors.toMap(Employee::getId, Employee::getFullName));
        Map<Long, Long> empCounts = empRepo.findByActiveTrueOrderByEmployeeCodeAsc().stream()
                .collect(Collectors.groupingBy(e -> e.getPod().getId(), Collectors.counting()));
        Map<Long, Long> brandCounts = brandRepo.findByActiveTrueOrderByNameAsc().stream()
                .collect(Collectors.groupingBy(b -> b.getPod().getId(), Collectors.counting()));
        return podRepo.findAll().stream().map(p -> new PodDto(
                p.getId(), p.getName(), p.getDescription(), p.getLeadEmployeeId(),
                p.getLeadEmployeeId() != null ? empNames.getOrDefault(p.getLeadEmployeeId(), "—") : "—",
                p.getColor(),
                empCounts.getOrDefault(p.getId(), 0L).intValue(),
                brandCounts.getOrDefault(p.getId(), 0L).intValue()
        )).toList();
    }

    @PostMapping("/pods")
    public PodDto createPod(@RequestBody PodRequest req) {
        Pod p = new Pod(req.name(), req.description(), req.color() != null ? req.color() : "#4f46e5");
        p.setLeadEmployeeId(req.leadEmployeeId());
        p = podRepo.save(p);
        String lead = p.getLeadEmployeeId() != null
                ? empRepo.findById(p.getLeadEmployeeId()).map(Employee::getFullName).orElse("—") : "—";
        return new PodDto(p.getId(), p.getName(), p.getDescription(), p.getLeadEmployeeId(), lead, p.getColor(), 0, 0);
    }

    @PutMapping("/pods/{id}")
    public PodDto updatePod(@PathVariable Long id, @RequestBody PodRequest req) {
        Pod p = podRepo.findById(id).orElseThrow(() -> new IllegalArgumentException("Pod not found: " + id));
        p.setName(req.name());
        p.setDescription(req.description());
        p.setLeadEmployeeId(req.leadEmployeeId());
        if (req.color() != null) p.setColor(req.color());
        p = podRepo.save(p);
        String lead = p.getLeadEmployeeId() != null
                ? empRepo.findById(p.getLeadEmployeeId()).map(Employee::getFullName).orElse("—") : "—";
        return new PodDto(p.getId(), p.getName(), p.getDescription(), p.getLeadEmployeeId(), lead, p.getColor(), 0, 0);
    }

    // ---------- EMPLOYEES ----------
    @GetMapping("/employees")
    public List<EmployeeDto> listEmployees() {
        Map<Long, List<Assignment>> byEmp = assignRepo.findByActiveTrue().stream()
                .collect(Collectors.groupingBy(a -> a.getEmployee().getId()));
        return empRepo.findAll().stream()
                .sorted(Comparator.comparing(Employee::getEmployeeCode))
                .map(e -> toEmployeeDto(e, byEmp.getOrDefault(e.getId(), List.of())))
                .toList();
    }

    @PostMapping("/employees")
    public EmployeeDto createEmployee(@RequestBody EmployeeRequest req) {
        Pod pod = podRepo.findById(req.podId()).orElseThrow(() -> new IllegalArgumentException("Pod not found"));
        Employee e = new Employee();
        applyEmployeeReq(e, req, pod);
        e = empRepo.save(e);
        return toEmployeeDto(e, List.of());
    }

    @PutMapping("/employees/{id}")
    public EmployeeDto updateEmployee(@PathVariable Long id, @RequestBody EmployeeRequest req) {
        Employee e = empRepo.findById(id).orElseThrow(() -> new IllegalArgumentException("Employee not found: " + id));
        Pod pod = podRepo.findById(req.podId()).orElseThrow(() -> new IllegalArgumentException("Pod not found"));
        applyEmployeeReq(e, req, pod);
        e = empRepo.save(e);
        revalidateAllRosters();
        return toEmployeeDto(e, assignRepo.findByEmployeeIdAndActiveTrue(e.getId()));
    }

    @DeleteMapping("/employees/{id}")
    @Transactional
    public void deleteEmployee(@PathVariable Long id) {
        Employee e = empRepo.findById(id).orElseThrow(() -> new IllegalArgumentException("Employee not found: " + id));
        e.setActive(false);
        empRepo.save(e);
        revalidateAllRosters();
    }

    private void applyEmployeeReq(Employee e, EmployeeRequest req, Pod pod) {
        e.setEmployeeCode(req.employeeCode());
        e.setFullName(req.fullName());
        e.setEmail(req.email());
        e.setRole(req.role());
        e.setPod(pod);
        e.setPreferredWeeklyOff(req.preferredWeeklyOff());
        e.setSecondaryWeeklyOff(req.secondaryWeeklyOff());
        e.setWeeklyOffCount(Math.max(1, Math.min(2, req.weeklyOffCount())));
        e.setShiftType(req.shiftType());
        e.setSkills(req.skills());
        e.setActive(req.active());
    }

    private EmployeeDto toEmployeeDto(Employee e, List<Assignment> ea) {
        List<String> brandCodes = ea.stream().map(a -> a.getBrand().getCode()).distinct().sorted().toList();
        List<String> procCodes = ea.stream().map(a -> a.getProcessType().getCode()).distinct().sorted().toList();
        return new EmployeeDto(
                e.getId(), e.getEmployeeCode(), e.getFullName(), e.getEmail(), e.getRole(),
                e.getPod().getId(), e.getPod().getName(),
                e.getPreferredWeeklyOff(), e.getSecondaryWeeklyOff(), e.getWeeklyOffCount(),
                e.getShiftType(), e.getSkills(), e.isActive(),
                brandCodes.size(), brandCodes, procCodes
        );
    }

    // ---------- PROCESS TYPES ----------
    @GetMapping("/processes")
    public List<ProcessTypeDto> listProcesses() {
        List<BrandProcessRule> rules = ruleRepo.findByActiveTrue();
        List<Assignment> assigns = assignRepo.findByActiveTrue();
        return procRepo.findAll().stream().map(p -> new ProcessTypeDto(
                p.getId(), p.getCode(), p.getName(), p.getDescription(), p.getColor(),
                (int) rules.stream().filter(r -> r.getProcessType().getId().equals(p.getId())).map(r -> r.getBrand().getId()).distinct().count(),
                (int) assigns.stream().filter(a -> a.getProcessType().getId().equals(p.getId())).map(a -> a.getEmployee().getId()).distinct().count()
        )).toList();
    }

    @PostMapping("/processes")
    public ProcessTypeDto createProcess(@RequestBody ProcessTypeRequest req) {
        ProcessType p = new ProcessType(req.code().toUpperCase(Locale.ROOT), req.name(), req.description(),
                req.color() != null ? req.color() : "#0284c7");
        p = procRepo.save(p);
        return new ProcessTypeDto(p.getId(), p.getCode(), p.getName(), p.getDescription(), p.getColor(), 0, 0);
    }

    // ---------- BRANDS & OPERATING RULES ----------
    @GetMapping("/brands")
    public List<BrandDto> listBrands() {
        Map<Long, List<BrandProcessRule>> rulesByBrand = ruleRepo.findAll().stream()
                .collect(Collectors.groupingBy(r -> r.getBrand().getId()));
        Map<Long, List<Assignment>> assignByBrand = assignRepo.findByActiveTrue().stream()
                .collect(Collectors.groupingBy(a -> a.getBrand().getId()));

        return brandRepo.findAll().stream()
                .sorted(Comparator.comparing(Brand::getName))
                .map(b -> toBrandDto(b, rulesByBrand.getOrDefault(b.getId(), List.of()), assignByBrand.getOrDefault(b.getId(), List.of())))
                .toList();
    }

    @PostMapping("/brands")
    public BrandDto createBrand(@RequestBody BrandRequest req) {
        Pod pod = podRepo.findById(req.podId()).orElseThrow(() -> new IllegalArgumentException("Pod not found"));
        Brand b = new Brand();
        b.setName(req.name());
        b.setCode(req.code().toUpperCase(Locale.ROOT));
        b.setPod(pod);
        b.setTier(req.tier());
        b.setActive(req.active());
        b.setNotes(req.notes());
        b = brandRepo.save(b);
        return toBrandDto(b, List.of(), List.of());
    }

    @PutMapping("/brands/{id}")
    public BrandDto updateBrand(@PathVariable Long id, @RequestBody BrandRequest req) {
        Brand b = brandRepo.findById(id).orElseThrow(() -> new IllegalArgumentException("Brand not found: " + id));
        Pod pod = podRepo.findById(req.podId()).orElseThrow(() -> new IllegalArgumentException("Pod not found"));
        b.setName(req.name());
        b.setCode(req.code().toUpperCase(Locale.ROOT));
        b.setPod(pod);
        b.setTier(req.tier());
        b.setActive(req.active());
        b.setNotes(req.notes());
        b = brandRepo.save(b);
        revalidateAllRosters();
        return toBrandDto(b, ruleRepo.findByBrandId(id), assignRepo.findByBrandIdAndActiveTrue(id));
    }

    @GetMapping("/rules")
    public List<BrandProcessRuleDto> listRules() {
        return ruleRepo.findAll().stream().map(this::toRuleDto).toList();
    }

    @PostMapping("/rules")
    @Transactional
    public BrandProcessRuleDto saveRule(@RequestBody BrandProcessRuleRequest req) {
        Brand brand = brandRepo.findById(req.brandId()).orElseThrow(() -> new IllegalArgumentException("Brand not found"));
        ProcessType proc = procRepo.findById(req.processTypeId()).orElseThrow(() -> new IllegalArgumentException("Process not found"));
        BrandProcessRule rule = ruleRepo.findByBrandIdAndProcessTypeId(brand.getId(), proc.getId())
                .orElseGet(BrandProcessRule::new);
        rule.setBrand(brand);
        rule.setProcessType(proc);
        rule.setOperatingCalendar(req.operatingCalendar());
        rule.setMinStaffWeekday(Math.max(0, req.minStaffWeekday()));
        rule.setMinStaffSunday(Math.max(0, req.minStaffSunday()));
        rule.setMinStaffHoliday(Math.max(0, req.minStaffHoliday()));
        rule.setActive(req.active());
        rule = ruleRepo.save(rule);
        ruleRepo.flush();
        revalidateAllRosters();
        return toRuleDto(rule);
    }

    @DeleteMapping("/rules/{id}")
    @Transactional
    public void deleteRule(@PathVariable Long id) {
        ruleRepo.deleteById(id);
        ruleRepo.flush();
        revalidateAllRosters();
    }

    // ---------- ASSIGNMENTS ----------
    @GetMapping("/assignments")
    public List<AssignmentDto> listAssignments() {
        return assignRepo.findAll().stream()
                .sorted(Comparator.comparing((Assignment a) -> a.getBrand().getName())
                        .thenComparing(a -> a.getProcessType().getCode()))
                .map(this::toAssignmentDto)
                .toList();
    }

    @PostMapping("/assignments")
    @Transactional
    public AssignmentDto saveAssignment(@RequestBody AssignmentRequest req) {
        Employee emp = empRepo.findById(req.employeeId()).orElseThrow(() -> new IllegalArgumentException("Employee not found"));
        Brand brand = brandRepo.findById(req.brandId()).orElseThrow(() -> new IllegalArgumentException("Brand not found"));
        ProcessType proc = procRepo.findById(req.processTypeId()).orElseThrow(() -> new IllegalArgumentException("Process not found"));
        Assignment a = assignRepo.findByEmployeeIdAndBrandIdAndProcessTypeId(emp.getId(), brand.getId(), proc.getId())
                .orElseGet(Assignment::new);
        a.setEmployee(emp);
        a.setBrand(brand);
        a.setProcessType(proc);
        a.setPrimaryAssignment(req.primaryAssignment());
        a.setShiftType(req.shiftType() != null ? req.shiftType() : emp.getShiftType());
        a.setActive(req.active());
        a = assignRepo.save(a);
        assignRepo.flush();
        revalidateAllRosters();
        return toAssignmentDto(a);
    }

    @DeleteMapping("/assignments/{id}")
    @Transactional
    public void deleteAssignment(@PathVariable Long id) {
        assignRepo.deleteById(id);
        assignRepo.flush();
        revalidateAllRosters();
    }

    // ---------- PUBLIC HOLIDAYS ----------
    @GetMapping("/holidays")
    public List<PublicHolidayDto> listHolidays() {
        return holidayRepo.findAllByOrderByHolidayDateAsc().stream()
                .map(h -> new PublicHolidayDto(h.getId(), h.getHolidayDate(), h.getName(), h.getHolidayType(), h.getYear()))
                .toList();
    }

    @PostMapping("/holidays")
    @Transactional
    public PublicHolidayDto createHoliday(@RequestBody PublicHolidayRequest req) {
        PublicHoliday h = holidayRepo.findByHolidayDate(req.holidayDate())
                .orElseGet(PublicHoliday::new);
        h.setHolidayDate(req.holidayDate());
        h.setName(req.name());
        h.setHolidayType(req.holidayType() != null ? req.holidayType() : "NATIONAL");
        h = holidayRepo.save(h);
        holidayRepo.flush();
        revalidateAllRosters();
        return new PublicHolidayDto(h.getId(), h.getHolidayDate(), h.getName(), h.getHolidayType(), h.getYear());
    }

    @DeleteMapping("/holidays/{id}")
    @Transactional
    public void deleteHoliday(@PathVariable Long id) {
        holidayRepo.deleteById(id);
        holidayRepo.flush();
        revalidateAllRosters();
    }

    private void revalidateAllRosters() {
        for (Roster r : rosterRepo.findAll()) {
            schedulingService.revalidateRoster(r.getId());
        }
    }

    private BrandDto toBrandDto(Brand b, List<BrandProcessRule> rules, List<Assignment> assigns) {
        int distinctEmps = (int) assigns.stream().map(a -> a.getEmployee().getId()).distinct().count();
        return new BrandDto(
                b.getId(), b.getName(), b.getCode(), b.getPod().getId(), b.getPod().getName(),
                b.getTier(), b.isActive(), b.getNotes(), distinctEmps, distinctEmps <= 1,
                rules.stream().map(this::toRuleDto).toList(),
                assigns.stream().map(this::toAssignmentDto).toList()
        );
    }

    private BrandProcessRuleDto toRuleDto(BrandProcessRule r) {
        return new BrandProcessRuleDto(
                r.getId(), r.getBrand().getId(), r.getBrand().getName(), r.getBrand().getCode(),
                r.getProcessType().getId(), r.getProcessType().getCode(), r.getProcessType().getName(),
                r.getProcessType().getColor(), r.getOperatingCalendar(),
                r.getMinStaffWeekday(), r.getMinStaffSunday(), r.getMinStaffHoliday(), r.isActive()
        );
    }

    private AssignmentDto toAssignmentDto(Assignment a) {
        return new AssignmentDto(
                a.getId(), a.getEmployee().getId(), a.getEmployee().getEmployeeCode(), a.getEmployee().getFullName(),
                a.getEmployee().getPod().getId(), a.getBrand().getId(), a.getBrand().getName(), a.getBrand().getCode(),
                a.getProcessType().getId(), a.getProcessType().getCode(), a.getProcessType().getName(),
                a.getProcessType().getColor(), a.isPrimaryAssignment(), a.getShiftType(), a.isActive()
        );
    }
}
