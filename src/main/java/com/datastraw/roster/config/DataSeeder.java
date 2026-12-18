package com.datastraw.roster.config;

import com.datastraw.roster.model.*;
import com.datastraw.roster.model.enums.*;
import com.datastraw.roster.repository.*;
import com.datastraw.roster.service.RosterSchedulingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final PodRepository podRepo;
    private final EmployeeRepository empRepo;
    private final ProcessTypeRepository procRepo;
    private final BrandRepository brandRepo;
    private final BrandProcessRuleRepository ruleRepo;
    private final AssignmentRepository assignRepo;
    private final PublicHolidayRepository holidayRepo;
    private final LeaveRequestRepository leaveRepo;
    private final RosterSchedulingService schedulingService;

    @Value("${app.seed-data:true}")
    private boolean seedData;

    @Value("${app.default-year:2026}")
    private int defaultYear;

    @Value("${app.default-month:12}")
    private int defaultMonth;

    public DataSeeder(
            PodRepository podRepo,
            EmployeeRepository empRepo,
            ProcessTypeRepository procRepo,
            BrandRepository brandRepo,
            BrandProcessRuleRepository ruleRepo,
            AssignmentRepository assignRepo,
            PublicHolidayRepository holidayRepo,
            LeaveRequestRepository leaveRepo,
            RosterSchedulingService schedulingService
    ) {
        this.podRepo = podRepo;
        this.empRepo = empRepo;
        this.procRepo = procRepo;
        this.brandRepo = brandRepo;
        this.ruleRepo = ruleRepo;
        this.assignRepo = assignRepo;
        this.holidayRepo = holidayRepo;
        this.leaveRepo = leaveRepo;
        this.schedulingService = schedulingService;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!seedData || podRepo.count() > 0) {
            return;
        }
        log.info("Seeding realistic Smart Roster sample dataset (34 employees, 4 pods, 20 brands: 16 solo / 4 multi)...");

        // 1. Pods
        Pod alpha = podRepo.save(new Pod("Pod Alpha", "Beauty, Wellness & Personal Care D2C brands", "#4f46e5"));
        Pod beta = podRepo.save(new Pod("Pod Beta", "Consumer Electronics & Lifestyle D2C brands", "#0284c7"));
        Pod gamma = podRepo.save(new Pod("Pod Gamma", "Apparel, Footwear & Fashion D2C brands", "#059669"));
        Pod delta = podRepo.save(new Pod("Pod Delta", "Food, Beverage, Pet Care & Home D2C brands", "#d97706"));

        // 2. Process Types
        ProcessType cs = procRepo.save(new ProcessType("CS", "Customer Support", "Inbound/outbound chat, email & voice customer support", "#4f46e5"));
        ProcessType acc = procRepo.save(new ProcessType("ACC", "Abandoned Cart Conversions", "Proactive cart recovery calls & WhatsApp follow-ups", "#0284c7"));
        ProcessType retention = procRepo.save(new ProcessType("RET", "Retention", "Repeat-order engagement, loyalty & win-back campaigns", "#059669"));
        ProcessType ndr = procRepo.save(new ProcessType("NDR", "Non-Delivery Reports", "Failed delivery coordination & RTO reduction", "#dc2626"));
        ProcessType catalog = procRepo.save(new ProcessType("CAT", "Catalog Ops", "SKU listing updates, pricing checks & promo banners", "#7c3aed"));
        ProcessType qa = procRepo.save(new ProcessType("QA", "Quality Audit", "Ticket audits, SLA monitoring & brand CSAT reviews", "#ea580c"));

        // 3. Employees (34 total across 4 pods)
        // Pod Alpha (9)
        Employee e01 = saveEmp("EMP-001", "Aarav Mehta", "aarav.mehta@opsflow.in", EmployeeRole.POD_LEAD, alpha, DayOfWeek.SUNDAY, ShiftType.DAY, "CS,QA,RET");
        Employee e02 = saveEmp("EMP-002", "Ananya Sharma", "ananya.sharma@opsflow.in", EmployeeRole.SENIOR_AGENT, alpha, DayOfWeek.TUESDAY, ShiftType.MORNING, "CS,ACC,RET");
        Employee e03 = saveEmp("EMP-003", "Kabir Joshi", "kabir.joshi@opsflow.in", EmployeeRole.AGENT, alpha, DayOfWeek.THURSDAY, ShiftType.MORNING, "CS,NDR");
        Employee e04 = saveEmp("EMP-004", "Meera Iyer", "meera.iyer@opsflow.in", EmployeeRole.AGENT, alpha, DayOfWeek.WEDNESDAY, ShiftType.DAY, "ACC,RET,CS");
        Employee e05 = saveEmp("EMP-005", "Ishaan Gupta", "ishaan.gupta@opsflow.in", EmployeeRole.AGENT, alpha, DayOfWeek.SUNDAY, ShiftType.DAY, "CS,ACC,NDR");
        Employee e06 = saveEmp("EMP-006", "Neha Desai", "neha.desai@opsflow.in", EmployeeRole.AGENT, alpha, DayOfWeek.MONDAY, ShiftType.DAY, "CS,RET");
        Employee e07 = saveEmp("EMP-007", "Siddharth Rao", "siddharth.rao@opsflow.in", EmployeeRole.AGENT, alpha, DayOfWeek.SUNDAY, ShiftType.EVENING, "CS,NDR");
        Employee e08 = saveEmp("EMP-008", "Riya Kapoor", "riya.kapoor@opsflow.in", EmployeeRole.AGENT, alpha, DayOfWeek.SATURDAY, ShiftType.DAY, "CS,ACC,CAT");
        Employee e09 = saveEmp("EMP-009", "Devansh Jain", "devansh.jain@opsflow.in", EmployeeRole.AGENT, alpha, DayOfWeek.FRIDAY, ShiftType.DAY, "CS,QA,RET");

        // Pod Beta (9)
        Employee e10 = saveEmp("EMP-010", "Priya Nair", "priya.nair@opsflow.in", EmployeeRole.POD_LEAD, beta, DayOfWeek.SUNDAY, ShiftType.DAY, "CS,QA,ACC");
        Employee e11 = saveEmp("EMP-011", "Vikram Singh", "vikram.singh@opsflow.in", EmployeeRole.SENIOR_AGENT, beta, DayOfWeek.TUESDAY, ShiftType.DAY, "CS,NDR");
        Employee e12 = saveEmp("EMP-012", "Tanya Bansal", "tanya.bansal@opsflow.in", EmployeeRole.AGENT, beta, DayOfWeek.WEDNESDAY, ShiftType.DAY, "ACC,CS,RET");
        Employee e13 = saveEmp("EMP-013", "Arjun Reddy", "arjun.reddy@opsflow.in", EmployeeRole.AGENT, beta, DayOfWeek.THURSDAY, ShiftType.DAY, "NDR,CS");
        Employee e14 = saveEmp("EMP-014", "Kavya Menon", "kavya.menon@opsflow.in", EmployeeRole.AGENT, beta, DayOfWeek.SUNDAY, ShiftType.DAY, "CS,ACC");
        Employee e15 = saveEmp("EMP-015", "Harsh Patel", "harsh.patel@opsflow.in", EmployeeRole.AGENT, beta, DayOfWeek.SUNDAY, ShiftType.MORNING, "CS,NDR,CAT");
        Employee e16 = saveEmp("EMP-016", "Pooja Malhotra", "pooja.malhotra@opsflow.in", EmployeeRole.AGENT, beta, DayOfWeek.MONDAY, ShiftType.DAY, "CS,RET");
        Employee e17 = saveEmp("EMP-017", "Nikhil Chopra", "nikhil.chopra@opsflow.in", EmployeeRole.AGENT, beta, DayOfWeek.SUNDAY, ShiftType.DAY, "CS,ACC,NDR");
        Employee e18 = saveEmp("EMP-018", "Simran Kaur", "simran.kaur@opsflow.in", EmployeeRole.AGENT, beta, DayOfWeek.FRIDAY, ShiftType.DAY, "CS,QA");

        // Pod Gamma (8)
        Employee e19 = saveEmp("EMP-019", "Rohan Kulkarni", "rohan.kulkarni@opsflow.in", EmployeeRole.POD_LEAD, gamma, DayOfWeek.SUNDAY, ShiftType.DAY, "CS,QA,RET");
        Employee e20 = saveEmp("EMP-020", "Diya Chatterjee", "diya.chatterjee@opsflow.in", EmployeeRole.SENIOR_AGENT, gamma, DayOfWeek.SUNDAY, ShiftType.DAY, "CS,ACC,CAT");
        Employee e21 = saveEmp("EMP-021", "Karan Bhatia", "karan.bhatia@opsflow.in", EmployeeRole.AGENT, gamma, DayOfWeek.TUESDAY, ShiftType.DAY, "CS,NDR");
        Employee e22 = saveEmp("EMP-022", "Shruti Agarwal", "shruti.agarwal@opsflow.in", EmployeeRole.AGENT, gamma, DayOfWeek.SUNDAY, ShiftType.MORNING, "CS,RET");
        Employee e23 = saveEmp("EMP-023", "Aditya Tiwari", "aditya.tiwari@opsflow.in", EmployeeRole.AGENT, gamma, DayOfWeek.WEDNESDAY, ShiftType.DAY, "CS,ACC,NDR");
        Employee e24 = saveEmp("EMP-024", "Nandini Pillai", "nandini.pillai@opsflow.in", EmployeeRole.AGENT, gamma, DayOfWeek.SUNDAY, ShiftType.DAY, "CS,CAT");
        Employee e25 = saveEmp("EMP-025", "Manav Saxena", "manav.saxena@opsflow.in", EmployeeRole.AGENT, gamma, DayOfWeek.SATURDAY, ShiftType.EVENING, "CS,NDR");
        Employee e26 = saveEmp("EMP-026", "Aditi Mishra", "aditi.mishra@opsflow.in", EmployeeRole.AGENT, gamma, DayOfWeek.THURSDAY, ShiftType.DAY, "CS,ACC,QA");

        // Pod Delta (8)
        Employee e27 = saveEmp("EMP-027", "Sneha Verma", "sneha.verma@opsflow.in", EmployeeRole.POD_LEAD, delta, DayOfWeek.SUNDAY, ShiftType.DAY, "CS,QA,NDR");
        Employee e28 = saveEmp("EMP-028", "Pranav Joshi", "pranav.joshi@opsflow.in", EmployeeRole.SENIOR_AGENT, delta, DayOfWeek.TUESDAY, ShiftType.DAY, "CS,NDR,RET");
        Employee e29 = saveEmp("EMP-029", "Tara Mukherjee", "tara.mukherjee@opsflow.in", EmployeeRole.AGENT, delta, DayOfWeek.WEDNESDAY, ShiftType.DAY, "CS,ACC");
        Employee e30 = saveEmp("EMP-030", "Varun Khanna", "varun.khanna@opsflow.in", EmployeeRole.AGENT, delta, DayOfWeek.THURSDAY, ShiftType.DAY, "ACC,NDR,CS");
        Employee e31 = saveEmp("EMP-031", "Sanya Arora", "sanya.arora@opsflow.in", EmployeeRole.AGENT, delta, DayOfWeek.SUNDAY, ShiftType.DAY, "CS,RET,NDR");
        Employee e32 = saveEmp("EMP-032", "Kunal Sinha", "kunal.sinha@opsflow.in", EmployeeRole.AGENT, delta, DayOfWeek.MONDAY, ShiftType.DAY, "CS,ACC");
        Employee e33 = saveEmp("EMP-033", "Mitali Shah", "mitali.shah@opsflow.in", EmployeeRole.AGENT, delta, DayOfWeek.SUNDAY, ShiftType.DAY, "CS,NDR,CAT");
        Employee e34 = saveEmp("EMP-034", "Yashwardhan Das", "yash.das@opsflow.in", EmployeeRole.AGENT, delta, DayOfWeek.FRIDAY, ShiftType.DAY, "CS,RET,QA");

        // Assign Pod Leads
        alpha.setLeadEmployeeId(e01.getId());
        beta.setLeadEmployeeId(e10.getId());
        gamma.setLeadEmployeeId(e19.getId());
        delta.setLeadEmployeeId(e27.getId());
        podRepo.saveAll(List.of(alpha, beta, gamma, delta));

        // 4. Brands — 20 Total: 4 Multi-Employee (20%) + 16 Single-Resource Dedicated (80%)
        // --- MULTI-EMPLOYEE BRANDS (4) ---

        // Multi 1: PureAura Skincare (Pod Alpha, 3 employees: e02 & e03 share CS 365d; e04 handles ACC & RET)
        Brand pureAura = saveBrand("PureAura Skincare", "PAURA", alpha, BrandTier.ENTERPRISE, "3-person team: overlapping 365-day CS + dedicated ACC/Retention.");
        saveRule(pureAura, cs, OperatingCalendar.ALWAYS_365, 1, 1, 1);
        saveRule(pureAura, acc, OperatingCalendar.DAILY_NO_HOLIDAYS, 1, 1, 0);
        saveRule(pureAura, retention, OperatingCalendar.MON_TO_SAT_NO_HOLIDAYS, 1, 0, 0);
        saveAssign(e02, pureAura, cs, true, ShiftType.MORNING);
        saveAssign(e03, pureAura, cs, false, ShiftType.MORNING);
        saveAssign(e04, pureAura, acc, true, ShiftType.DAY);
        saveAssign(e04, pureAura, retention, true, ShiftType.DAY);

        // Multi 2: VoltGear Electronics (Pod Beta, 3 employees: e11 & e12 share CS 365d; e13 handles NDR; e12 also handles ACC)
        Brand voltGear = saveBrand("VoltGear Electronics", "VOLT", beta, BrandTier.ENTERPRISE, "High-volume electronics: 2 share CS (365-day), separate ACC and NDR.");
        saveRule(voltGear, cs, OperatingCalendar.ALWAYS_365, 1, 1, 1);
        saveRule(voltGear, acc, OperatingCalendar.DAILY_NO_HOLIDAYS, 1, 1, 0);
        saveRule(voltGear, ndr, OperatingCalendar.MON_TO_SAT_NO_HOLIDAYS, 1, 0, 0);
        saveAssign(e11, voltGear, cs, true, ShiftType.DAY);
        saveAssign(e12, voltGear, cs, false, ShiftType.DAY);
        saveAssign(e12, voltGear, acc, true, ShiftType.DAY);
        saveAssign(e13, voltGear, ndr, true, ShiftType.DAY);

        // Multi 3: BrewCraft Coffee (Pod Delta, 3 employees: e28 & e29 share CS; e32 handles NDR across BrewCraft & UrbanPaw!)
        Brand brewCraft = saveBrand("BrewCraft Coffee", "BREW", delta, BrandTier.GROWTH, "3-person coffee subscription brand with staggered weekly offs and shared NDR specialist.");
        saveRule(brewCraft, cs, OperatingCalendar.ALWAYS_365, 1, 1, 1);
        saveRule(brewCraft, acc, OperatingCalendar.MON_TO_SAT_NO_HOLIDAYS, 1, 0, 0);
        saveRule(brewCraft, ndr, OperatingCalendar.MON_TO_SAT_NO_HOLIDAYS, 1, 0, 0);
        saveAssign(e28, brewCraft, cs, true, ShiftType.DAY);
        saveAssign(e29, brewCraft, cs, false, ShiftType.DAY);
        saveAssign(e29, brewCraft, acc, true, ShiftType.DAY);
        saveAssign(e32, brewCraft, ndr, false, ShiftType.DAY); // Multi-brand specialist (BrewCraft + UrbanPaw)

        // Multi 4: UrbanPaw Pet Care (Pod Delta, 2 employees: separate processes)
        Brand urbanPaw = saveBrand("UrbanPaw Pet Care", "UPAW", delta, BrandTier.GROWTH, "2-person pet care brand: dedicated CS (365-day) vs NDR/Retention.");
        saveRule(urbanPaw, cs, OperatingCalendar.ALWAYS_365, 1, 1, 1);
        saveRule(urbanPaw, ndr, OperatingCalendar.MON_TO_SAT_NO_HOLIDAYS, 1, 0, 0);
        saveRule(urbanPaw, retention, OperatingCalendar.MON_TO_FRI_NO_HOLIDAYS, 1, 0, 0);
        saveAssign(e31, urbanPaw, cs, true, ShiftType.DAY);
        saveAssign(e32, urbanPaw, ndr, true, ShiftType.DAY);
        saveAssign(e32, urbanPaw, retention, true, ShiftType.DAY);

        // --- SINGLE-RESOURCE DEDICATED BRANDS (16 = 80% of 20 brands) ---

        // Pod Alpha solo brands (4)
        soloBrand("GlowRoot Organics", "GLOW", alpha, BrandTier.STANDARD, e05, ShiftType.DAY,
                Map.of(cs, OperatingCalendar.MON_TO_SAT_NO_HOLIDAYS, acc, OperatingCalendar.MON_TO_SAT_NO_HOLIDAYS));
        soloBrand("VelvetMane Haircare", "VMAN", alpha, BrandTier.GROWTH, e06, ShiftType.DAY,
                Map.of(cs, OperatingCalendar.ALWAYS_365, retention, OperatingCalendar.MON_TO_SAT_NO_HOLIDAYS));
        soloBrand("CalmMist Aromas", "CMST", alpha, BrandTier.STANDARD, e07, ShiftType.EVENING,
                Map.of(cs, OperatingCalendar.MON_TO_SAT_NO_HOLIDAYS, ndr, OperatingCalendar.MON_TO_SAT_NO_HOLIDAYS));
        soloBrand("DermaNest Labs", "DNST", alpha, BrandTier.GROWTH, e08, ShiftType.DAY,
                Map.of(cs, OperatingCalendar.DAILY_NO_HOLIDAYS, acc, OperatingCalendar.MON_TO_SAT_NO_HOLIDAYS, catalog, OperatingCalendar.MON_TO_FRI_NO_HOLIDAYS));

        // Pod Beta solo brands (4)
        soloBrand("SoundPulse Audio", "SPUL", beta, BrandTier.GROWTH, e14, ShiftType.DAY,
                Map.of(cs, OperatingCalendar.MON_TO_SAT_NO_HOLIDAYS, acc, OperatingCalendar.MON_TO_SAT_NO_HOLIDAYS));
        soloBrand("FitBand Wearable", "FBAN", beta, BrandTier.STANDARD, e15, ShiftType.MORNING,
                Map.of(cs, OperatingCalendar.ALWAYS_365, ndr, OperatingCalendar.MON_TO_SAT_NO_HOLIDAYS));
        soloBrand("LumenDesk Smart Home", "LDES", beta, BrandTier.STANDARD, e16, ShiftType.DAY,
                Map.of(cs, OperatingCalendar.MON_TO_SAT_NO_HOLIDAYS, retention, OperatingCalendar.MON_TO_FRI_NO_HOLIDAYS));
        soloBrand("TrekMate Gadgets", "TREK", beta, BrandTier.GROWTH, e17, ShiftType.DAY,
                Map.of(cs, OperatingCalendar.DAILY_NO_HOLIDAYS, acc, OperatingCalendar.MON_TO_SAT_NO_HOLIDAYS, ndr, OperatingCalendar.MON_TO_SAT_NO_HOLIDAYS));

        // Pod Gamma solo brands (6)
        soloBrand("ThreadCraft Apparel", "THRD", gamma, BrandTier.GROWTH, e20, ShiftType.DAY,
                Map.of(cs, OperatingCalendar.MON_TO_SAT_NO_HOLIDAYS, acc, OperatingCalendar.MON_TO_SAT_NO_HOLIDAYS, catalog, OperatingCalendar.MON_TO_FRI_NO_HOLIDAYS));
        soloBrand("StrideLab Sneakers", "STRD", gamma, BrandTier.GROWTH, e21, ShiftType.DAY,
                Map.of(cs, OperatingCalendar.ALWAYS_365, ndr, OperatingCalendar.MON_TO_SAT_NO_HOLIDAYS));
        soloBrand("SaffronLoom Ethnic", "SAFF", gamma, BrandTier.STANDARD, e22, ShiftType.MORNING,
                Map.of(cs, OperatingCalendar.MON_TO_SAT_NO_HOLIDAYS, retention, OperatingCalendar.MON_TO_SAT_NO_HOLIDAYS));
        soloBrand("CloudKnit Basics", "CKNT", gamma, BrandTier.STANDARD, e23, ShiftType.DAY,
                Map.of(cs, OperatingCalendar.DAILY_NO_HOLIDAYS, acc, OperatingCalendar.MON_TO_SAT_NO_HOLIDAYS, ndr, OperatingCalendar.MON_TO_SAT_NO_HOLIDAYS));
        soloBrand("SolaceActive Wear", "SACT", gamma, BrandTier.STANDARD, e24, ShiftType.DAY,
                Map.of(cs, OperatingCalendar.MON_TO_SAT_NO_HOLIDAYS, catalog, OperatingCalendar.MON_TO_FRI_NO_HOLIDAYS));
        soloBrand("NoirEdge Eyewear", "NOIR", gamma, BrandTier.GROWTH, e25, ShiftType.EVENING,
                Map.of(cs, OperatingCalendar.DAILY_NO_HOLIDAYS, ndr, OperatingCalendar.MON_TO_SAT_NO_HOLIDAYS));

        // Pod Delta solo brands (2)
        soloBrand("NutriBite Snacks", "NUTR", delta, BrandTier.STANDARD, e33, ShiftType.DAY,
                Map.of(cs, OperatingCalendar.MON_TO_SAT_NO_HOLIDAYS, ndr, OperatingCalendar.MON_TO_SAT_NO_HOLIDAYS, catalog, OperatingCalendar.MON_TO_FRI_NO_HOLIDAYS));
        soloBrand("SpiceTrail Kitchens", "SPIC", delta, BrandTier.GROWTH, e34, ShiftType.DAY,
                Map.of(cs, OperatingCalendar.ALWAYS_365, retention, OperatingCalendar.MON_TO_SAT_NO_HOLIDAYS));

        // Add Catalog Ops rule to VoltGear (handled by existing member e13, keeping team size at 3)
        saveRule(voltGear, catalog, OperatingCalendar.MON_TO_FRI_NO_HOLIDAYS, 1, 0, 0);
        saveAssign(e13, voltGear, catalog, false, ShiftType.DAY);

        // Cross-pod QA & backup floaters available for emergency/leave coverage: e09 (Alpha), e18 (Beta), e26 (Gamma), e30 (Delta)
        log.info("Pod leads seeded: {}, {}, {}, {}; backup floaters ready: {}, {}, {}, {}",
                e01.getFullName(), e10.getFullName(), e19.getFullName(), e27.getFullName(),
                e09.getFullName(), e18.getFullName(), e26.getFullName(), e30.getFullName());

        // 5. Public Holidays (2026 & 2027)
        holidayRepo.saveAll(List.of(
                new PublicHoliday(LocalDate.of(2026, 1, 1), "New Year's Day", "NATIONAL"),
                new PublicHoliday(LocalDate.of(2026, 1, 26), "Republic Day", "NATIONAL"),
                new PublicHoliday(LocalDate.of(2026, 3, 4), "Holi", "NATIONAL"),
                new PublicHoliday(LocalDate.of(2026, 5, 1), "May Day", "REGIONAL"),
                new PublicHoliday(LocalDate.of(2026, 8, 15), "Independence Day", "NATIONAL"),
                new PublicHoliday(LocalDate.of(2026, 10, 2), "Gandhi Jayanti", "NATIONAL"),
                new PublicHoliday(LocalDate.of(2026, 11, 8), "Diwali", "NATIONAL"),
                new PublicHoliday(LocalDate.of(2026, 12, 25), "Christmas Day", "NATIONAL"),
                new PublicHoliday(LocalDate.of(2027, 1, 1), "New Year's Day", "NATIONAL"),
                new PublicHoliday(LocalDate.of(2027, 1, 26), "Republic Day", "NATIONAL"),
                new PublicHoliday(LocalDate.of(2027, 3, 22), "Holi", "NATIONAL")
        ));

        // 6. Planned Leaves & Comp-Offs for December 2026
        // Case A: Solo brand manager (VelvetMane Haircare - e06) on planned leave -> triggers SINGLE_RESOURCE_RISK conflict!
        saveLeave(e06, LocalDate.of(2026, 12, 14), LocalDate.of(2026, 12, 15),
                LeaveType.PLANNED_LEAVE, LeaveStatus.APPROVED, "Family wedding (solo brand - needs backup cover)");

        // Case B: 1 of 3 team members on PureAura (e02) on leave -> e03 covers CS smoothly on overlapping weekdays!
        saveLeave(e02, LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 11),
                LeaveType.COMP_OFF, LeaveStatus.APPROVED, "Comp-off for November sale weekend");

        // Case C: Multi-brand NDR/RET specialist (e32 - BrewCraft & UrbanPaw) on sick leave -> flags MULTI_BRAND_IMPACT across both brands!
        saveLeave(e32, LocalDate.of(2026, 12, 21), LocalDate.of(2026, 12, 22),
                LeaveType.SICK_LEAVE, LeaveStatus.APPROVED, "Fever & rest advised (multi-brand impact)");

        // Case D: Solo brand manager (TrekMate Gadgets - e17) pending leave request -> awaiting Ops Manager review
        saveLeave(e17, LocalDate.of(2026, 12, 28), LocalDate.of(2026, 12, 29),
                LeaveType.PLANNED_LEAVE, LeaveStatus.PENDING, "Year-end vacation request");

        // Case E: Solo brand manager (StrideLab Sneakers - e21) on leave -> another solo conflict example
        saveLeave(e21, LocalDate.of(2026, 12, 22), LocalDate.of(2026, 12, 22),
                LeaveType.COMP_OFF, LeaveStatus.APPROVED, "Comp-off requested post launch sprint");

        // Flush everything before generating the initial roster
        podRepo.flush();
        empRepo.flush();
        brandRepo.flush();
        ruleRepo.flush();
        assignRepo.flush();
        holidayRepo.flush();
        leaveRepo.flush();

        // 7. Generate initial roster for default month (Dec 2026)
        schedulingService.generateRoster(defaultYear, defaultMonth, false);
        log.info("Seed complete! Initial roster generated for {}-{}.", defaultYear, defaultMonth);
    }

    private Employee saveEmp(String code, String name, String email, EmployeeRole role, Pod pod,
                             DayOfWeek prefOff, ShiftType shift, String skills) {
        Employee e = new Employee();
        e.setEmployeeCode(code);
        e.setFullName(name);
        e.setEmail(email);
        e.setRole(role);
        e.setPod(pod);
        e.setPreferredWeeklyOff(prefOff);
        e.setWeeklyOffCount(1);
        e.setShiftType(shift);
        e.setSkills(skills);
        e.setActive(true);
        return empRepo.save(e);
    }

    private Brand saveBrand(String name, String code, Pod pod, BrandTier tier, String notes) {
        Brand b = new Brand();
        b.setName(name);
        b.setCode(code);
        b.setPod(pod);
        b.setTier(tier);
        b.setNotes(notes);
        b.setActive(true);
        return brandRepo.save(b);
    }

    private void soloBrand(String name, String code, Pod pod, BrandTier tier, Employee owner, ShiftType shift,
                           Map<ProcessType, OperatingCalendar> processRules) {
        Brand b = saveBrand(name, code, pod, tier, "Single-resource dedicated brand managed end-to-end by " + owner.getFullName() + ".");
        for (Map.Entry<ProcessType, OperatingCalendar> entry : processRules.entrySet()) {
            OperatingCalendar cal = entry.getValue();
            int sunMin = (cal == OperatingCalendar.ALWAYS_365 || cal == OperatingCalendar.DAILY_NO_HOLIDAYS) ? 1 : 0;
            int holMin = (cal == OperatingCalendar.ALWAYS_365) ? 1 : 0;
            saveRule(b, entry.getKey(), cal, 1, sunMin, holMin);
            saveAssign(owner, b, entry.getKey(), true, shift);
        }
    }

    private void saveRule(Brand brand, ProcessType proc, OperatingCalendar cal, int weekday, int sunday, int holiday) {
        BrandProcessRule r = new BrandProcessRule();
        r.setBrand(brand);
        r.setProcessType(proc);
        r.setOperatingCalendar(cal);
        r.setMinStaffWeekday(weekday);
        r.setMinStaffSunday(sunday);
        r.setMinStaffHoliday(holiday);
        r.setActive(true);
        ruleRepo.save(r);
    }

    private void saveAssign(Employee emp, Brand brand, ProcessType proc, boolean primary, ShiftType shift) {
        Assignment a = new Assignment();
        a.setEmployee(emp);
        a.setBrand(brand);
        a.setProcessType(proc);
        a.setPrimaryAssignment(primary);
        a.setShiftType(shift);
        a.setActive(true);
        assignRepo.save(a);
    }

    private void saveLeave(Employee emp, LocalDate start, LocalDate end, LeaveType type, LeaveStatus status, String reason) {
        LeaveRequest lr = new LeaveRequest();
        lr.setEmployee(emp);
        lr.setStartDate(start);
        lr.setEndDate(end);
        lr.setLeaveType(type);
        lr.setStatus(status);
        lr.setReason(reason);
        leaveRepo.save(lr);
    }
}
