package com.datastraw.roster.model;

import com.datastraw.roster.model.enums.ConflictSeverity;
import com.datastraw.roster.model.enums.ConflictType;
import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(
        name = "roster_conflicts",
        indexes = @Index(name = "idx_conflict_roster_date", columnList = "roster_id, conflict_date")
)
public class RosterConflict {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "roster_id", nullable = false)
    private Roster roster;

    @Column(name = "conflict_date", nullable = false)
    private LocalDate conflictDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ConflictSeverity severity;

    @Enumerated(EnumType.STRING)
    @Column(name = "conflict_type", nullable = false, length = 35)
    private ConflictType conflictType;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "brand_id")
    private Brand brand;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "process_type_id")
    private ProcessType processType;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "employee_id")
    private Employee employee;

    @Column(name = "required_count", nullable = false)
    private int requiredCount;

    @Column(name = "available_count", nullable = false)
    private int availableCount;

    @Column(nullable = false, length = 600)
    private String message;

    @Column(name = "suggested_resolution", length = 600)
    private String suggestedResolution;

    public RosterConflict() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Roster getRoster() { return roster; }
    public void setRoster(Roster roster) { this.roster = roster; }

    public LocalDate getConflictDate() { return conflictDate; }
    public void setConflictDate(LocalDate conflictDate) { this.conflictDate = conflictDate; }

    public ConflictSeverity getSeverity() { return severity; }
    public void setSeverity(ConflictSeverity severity) { this.severity = severity; }

    public ConflictType getConflictType() { return conflictType; }
    public void setConflictType(ConflictType conflictType) { this.conflictType = conflictType; }

    public Brand getBrand() { return brand; }
    public void setBrand(Brand brand) { this.brand = brand; }

    public ProcessType getProcessType() { return processType; }
    public void setProcessType(ProcessType processType) { this.processType = processType; }

    public Employee getEmployee() { return employee; }
    public void setEmployee(Employee employee) { this.employee = employee; }

    public int getRequiredCount() { return requiredCount; }
    public void setRequiredCount(int requiredCount) { this.requiredCount = requiredCount; }

    public int getAvailableCount() { return availableCount; }
    public void setAvailableCount(int availableCount) { this.availableCount = availableCount; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public String getSuggestedResolution() { return suggestedResolution; }
    public void setSuggestedResolution(String suggestedResolution) { this.suggestedResolution = suggestedResolution; }
}
