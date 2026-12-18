package com.datastraw.roster.model;

import com.datastraw.roster.model.enums.DayStatus;
import com.datastraw.roster.model.enums.ShiftType;
import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(
        name = "roster_entries",
        uniqueConstraints = @UniqueConstraint(columnNames = {"roster_id", "employee_id", "entry_date"}),
        indexes = {
                @Index(name = "idx_entry_roster_date", columnList = "roster_id, entry_date"),
                @Index(name = "idx_entry_roster_emp", columnList = "roster_id, employee_id")
        }
)
public class RosterEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "roster_id", nullable = false)
    private Roster roster;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @Column(name = "entry_date", nullable = false)
    private LocalDate entryDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private DayStatus status = DayStatus.WORKING;

    @Enumerated(EnumType.STRING)
    @Column(name = "shift_type", length = 20)
    private ShiftType shiftType = ShiftType.DAY;

    @Column(name = "manual_override", nullable = false)
    private boolean manualOverride = false;

    @Column(name = "override_note", length = 300)
    private String overrideNote;

    @Column(name = "covering_for_brand_id")
    private Long coveringForBrandId;

    @Column(name = "covering_for_process_id")
    private Long coveringForProcessId;

    public RosterEntry() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Roster getRoster() { return roster; }
    public void setRoster(Roster roster) { this.roster = roster; }

    public Employee getEmployee() { return employee; }
    public void setEmployee(Employee employee) { this.employee = employee; }

    public LocalDate getEntryDate() { return entryDate; }
    public void setEntryDate(LocalDate entryDate) { this.entryDate = entryDate; }

    public DayStatus getStatus() { return status; }
    public void setStatus(DayStatus status) { this.status = status; }

    public ShiftType getShiftType() { return shiftType; }
    public void setShiftType(ShiftType shiftType) { this.shiftType = shiftType; }

    public boolean isManualOverride() { return manualOverride; }
    public void setManualOverride(boolean manualOverride) { this.manualOverride = manualOverride; }

    public String getOverrideNote() { return overrideNote; }
    public void setOverrideNote(String overrideNote) { this.overrideNote = overrideNote; }

    public Long getCoveringForBrandId() { return coveringForBrandId; }
    public void setCoveringForBrandId(Long coveringForBrandId) { this.coveringForBrandId = coveringForBrandId; }

    public Long getCoveringForProcessId() { return coveringForProcessId; }
    public void setCoveringForProcessId(Long coveringForProcessId) { this.coveringForProcessId = coveringForProcessId; }
}
