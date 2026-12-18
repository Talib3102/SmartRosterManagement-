package com.datastraw.roster.model;

import com.datastraw.roster.model.enums.RosterStatus;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "rosters",
        uniqueConstraints = @UniqueConstraint(columnNames = {"roster_year", "roster_month"})
)
public class Roster {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "roster_year", nullable = false)
    private int year;

    @Column(name = "roster_month", nullable = false)
    private int month;

    @Column(nullable = false, length = 80)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RosterStatus status = RosterStatus.DRAFT;

    @Column(name = "generated_at")
    private LocalDateTime generatedAt;

    @Column(name = "published_at")
    private LocalDateTime publishedAt;

    @Column(name = "mandatory_conflict_count", nullable = false)
    private int mandatoryConflictCount;

    @Column(name = "preference_conflict_count", nullable = false)
    private int preferenceConflictCount;

    @Column(length = 500)
    private String notes;

    public Roster() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public int getYear() { return year; }
    public void setYear(int year) { this.year = year; }

    public int getMonth() { return month; }
    public void setMonth(int month) { this.month = month; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public RosterStatus getStatus() { return status; }
    public void setStatus(RosterStatus status) { this.status = status; }

    public LocalDateTime getGeneratedAt() { return generatedAt; }
    public void setGeneratedAt(LocalDateTime generatedAt) { this.generatedAt = generatedAt; }

    public LocalDateTime getPublishedAt() { return publishedAt; }
    public void setPublishedAt(LocalDateTime publishedAt) { this.publishedAt = publishedAt; }

    public int getMandatoryConflictCount() { return mandatoryConflictCount; }
    public void setMandatoryConflictCount(int mandatoryConflictCount) { this.mandatoryConflictCount = mandatoryConflictCount; }

    public int getPreferenceConflictCount() { return preferenceConflictCount; }
    public void setPreferenceConflictCount(int preferenceConflictCount) { this.preferenceConflictCount = preferenceConflictCount; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
