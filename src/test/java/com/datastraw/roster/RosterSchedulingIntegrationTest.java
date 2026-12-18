package com.datastraw.roster;

import com.datastraw.roster.dto.ApiDtos.*;
import com.datastraw.roster.model.Employee;
import com.datastraw.roster.model.Roster;
import com.datastraw.roster.model.enums.ConflictSeverity;
import com.datastraw.roster.model.enums.ConflictType;
import com.datastraw.roster.repository.EmployeeRepository;
import com.datastraw.roster.repository.RosterRepository;
import com.datastraw.roster.service.RosterSchedulingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class RosterSchedulingIntegrationTest {

    @Autowired
    private RosterSchedulingService schedulingService;

    @Autowired
    private RosterRepository rosterRepo;

    @Autowired
    private EmployeeRepository employeeRepo;

    @Test
    void seededDatasetMatchesRealistic80_20Requirements() {
        Roster roster = rosterRepo.findByYearAndMonth(2026, 12).orElseThrow();
        RosterDetailDto detail = schedulingService.getRosterDetail(roster.getId());

        assertTrue(detail.summary().totalEmployees() >= 30, "Must have at least 30 employees");
        assertEquals(20, detail.summary().totalBrands(), "Seeded dataset has 20 brands");
        assertEquals(16, detail.summary().singleResourceBrands(), "80% (16) should be single-resource brands");
        assertEquals(4, detail.summary().multiEmployeeBrands(), "20% (4) should be multi-employee brands");
        assertEquals(4, detail.pods().size(), "Should have 4 operational pods");
    }

    @Test
    void soloBrandManagerOnLeaveCreatesSingleResourceRiskWithBackupCandidates() {
        Roster roster = rosterRepo.findByYearAndMonth(2026, 12).orElseThrow();
        RosterDetailDto detail = schedulingService.getRosterDetail(roster.getId());

        RosterConflictDto soloConflict = detail.conflicts().stream()
                .filter(c -> c.conflictType() == ConflictType.SINGLE_RESOURCE_RISK
                        && "VMAN".equals(c.brandCode())
                        && c.conflictDate().equals(LocalDate.of(2026, 12, 14)))
                .findFirst()
                .orElse(null);

        assertNotNull(soloConflict, "VelvetMane Haircare (solo) must flag SINGLE_RESOURCE_RISK on 2026-12-14");
        assertEquals(ConflictSeverity.MANDATORY, soloConflict.severity());
        assertFalse(soloConflict.backupCandidates().isEmpty(), "Should recommend backup candidates");
    }

    @Test
    void multiBrandEmployeeLeaveFlagsMultiBrandImpact() {
        Roster roster = rosterRepo.findByYearAndMonth(2026, 12).orElseThrow();
        RosterDetailDto detail = schedulingService.getRosterDetail(roster.getId());

        boolean hasMultiBrandNotice = detail.conflicts().stream()
                .anyMatch(c -> c.conflictType() == ConflictType.MULTI_BRAND_IMPACT
                        && "Kunal Sinha".equals(c.employeeName()));

        assertTrue(hasMultiBrandNotice, "Kunal Sinha (BrewCraft + UrbanPaw) sick leave should flag MULTI_BRAND_IMPACT");
    }

    @Test
    void simulatingSoloVsTeamLeaveProducesAccurateImpact() {
        Roster roster = rosterRepo.findByYearAndMonth(2026, 12).orElseThrow();
        Employee soloOwner = employeeRepo.findByEmployeeCode("EMP-015").orElseThrow(); // FitBand Wearable (solo, 365d CS)
        Employee teamMember = employeeRepo.findByEmployeeCode("EMP-003").orElseThrow(); // PureAura CS (2 members)

        LocalDate testDate = LocalDate.of(2026, 12, 18); // Friday
        LeaveImpactResponseDto soloImpact = schedulingService.simulateLeaveImpact(
                soloOwner.getId(), testDate, testDate, roster.getId());
        assertFalse(soloImpact.safeToApprove(), "Solo 365-day brand manager leave must NOT be marked safe");
        assertTrue(soloImpact.totalGapSlots() >= 1);

        LeaveImpactResponseDto teamImpact = schedulingService.simulateLeaveImpact(
                teamMember.getId(), testDate, testDate, roster.getId());
        assertTrue(teamImpact.safeToApprove(), "1 of 2 overlapping CS teammates on a Friday should be absorbed safely");
        assertEquals(0, teamImpact.totalGapSlots());
    }

    @Test
    void assigningBackupCoverResolvesMandatoryConflict() {
        Roster roster = rosterRepo.findByYearAndMonth(2026, 12).orElseThrow();
        RosterDetailDto before = schedulingService.getRosterDetail(roster.getId());

        RosterConflictDto target = before.conflicts().stream()
                .filter(c -> c.conflictType() == ConflictType.SINGLE_RESOURCE_RISK
                        && "VMAN".equals(c.brandCode())
                        && "CS".equals(c.processCode())
                        && c.conflictDate().equals(LocalDate.of(2026, 12, 14)))
                .findFirst()
                .orElseThrow();

        BackupCandidateDto bestBackup = target.backupCandidates().get(0);
        RosterDetailDto after = schedulingService.applyBackupCover(
                roster.getId(),
                new ApplyBackupRequest(bestBackup.employeeId(), target.conflictDate(),
                        target.brandId(), target.processTypeId(), "Unit test cover")
        );

        assertTrue(after.summary().mandatoryConflictCount() < before.summary().mandatoryConflictCount(),
                "Assigning a backup cover must reduce mandatory conflict count");
    }

    @Test
    void exportsValidCsvWithEmployeeRows() {
        Roster roster = rosterRepo.findByYearAndMonth(2026, 12).orElseThrow();
        String csv = schedulingService.exportRosterCsv(roster.getId());
        assertTrue(csv.startsWith("Employee Code,Employee Name,Pod,Preferred Off,Shift,2026-12-01"));
        assertTrue(csv.contains("EMP-001,Aarav Mehta"));
    }
}
