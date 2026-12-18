package com.datastraw.roster.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "roster_change_logs")
public class RosterChangeLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "roster_id")
    private Roster roster;

    @Column(nullable = false, length = 60)
    private String action;

    @Column(nullable = false, length = 500)
    private String description;

    @Column(name = "impact_summary", length = 600)
    private String impactSummary;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public RosterChangeLog() {}

    public RosterChangeLog(Roster roster, String action, String description, String impactSummary) {
        this.roster = roster;
        this.action = action;
        this.description = description;
        this.impactSummary = impactSummary;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Roster getRoster() { return roster; }
    public void setRoster(Roster roster) { this.roster = roster; }

    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getImpactSummary() { return impactSummary; }
    public void setImpactSummary(String impactSummary) { this.impactSummary = impactSummary; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
