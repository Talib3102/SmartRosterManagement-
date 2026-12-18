package com.datastraw.roster.controller;

import com.datastraw.roster.dto.ApiDtos.*;
import com.datastraw.roster.model.Roster;
import com.datastraw.roster.repository.RosterRepository;
import com.datastraw.roster.service.RosterSchedulingService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/rosters")
public class RosterController {

    private final RosterRepository rosterRepo;
    private final RosterSchedulingService schedulingService;

    public RosterController(RosterRepository rosterRepo, RosterSchedulingService schedulingService) {
        this.rosterRepo = rosterRepo;
        this.schedulingService = schedulingService;
    }

    @GetMapping
    public List<RosterSummaryDto> listRosters() {
        return rosterRepo.findAllByOrderByYearDescMonthDesc().stream()
                .map(schedulingService::buildSummary)
                .toList();
    }

    @GetMapping("/{id}")
    public RosterDetailDto getRoster(@PathVariable Long id) {
        return schedulingService.getRosterDetail(id);
    }

    @GetMapping("/by-month")
    public RosterDetailDto getByMonth(@RequestParam int year, @RequestParam int month) {
        return schedulingService.getRosterDetailByMonth(year, month);
    }

    @GetMapping("/{id}/overview")
    public DashboardOverviewDto getOverview(@PathVariable Long id) {
        return schedulingService.getDashboardOverview(id);
    }

    @PostMapping("/generate")
    public RosterDetailDto generate(@RequestBody GenerateRosterRequest req) {
        Roster roster = schedulingService.generateRoster(req.year(), req.month(), req.preserveOverrides());
        return schedulingService.getRosterDetail(roster.getId());
    }

    @PostMapping("/{id}/revalidate")
    public RosterDetailDto revalidate(@PathVariable Long id) {
        schedulingService.revalidateRoster(id);
        return schedulingService.getRosterDetail(id);
    }

    @PostMapping("/{id}/publish")
    public RosterSummaryDto publish(@PathVariable Long id) {
        return schedulingService.publishRoster(id);
    }

    @PutMapping("/{id}/entries")
    public RosterDetailDto updateEntry(@PathVariable Long id, @RequestBody RosterEntryUpdateRequest req) {
        schedulingService.updateRosterEntry(id, req);
        return schedulingService.getRosterDetail(id);
    }

    @PostMapping("/{id}/apply-backup")
    public RosterDetailDto applyBackup(@PathVariable Long id, @RequestBody ApplyBackupRequest req) {
        return schedulingService.applyBackupCover(id, req);
    }

    @GetMapping("/{id}/export/csv")
    public ResponseEntity<String> exportCsv(@PathVariable Long id) {
        Roster r = rosterRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Roster not found: " + id));
        String csv = schedulingService.exportRosterCsv(id);
        String filename = String.format("smart-roster-%d-%02d.csv", r.getYear(), r.getMonth());
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv);
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP", "service", "smart-roster");
    }
}
