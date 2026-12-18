package com.datastraw.roster.model;

import com.datastraw.roster.model.enums.BrandTier;
import jakarta.persistence.*;

@Entity
@Table(name = "brands")
public class Brand {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @Column(nullable = false, unique = true, length = 20)
    private String code;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "pod_id", nullable = false)
    private Pod pod;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BrandTier tier = BrandTier.STANDARD;

    @Column(nullable = false)
    private boolean active = true;

    @Column(length = 300)
    private String notes;

    public Brand() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public Pod getPod() { return pod; }
    public void setPod(Pod pod) { this.pod = pod; }

    public BrandTier getTier() { return tier; }
    public void setTier(BrandTier tier) { this.tier = tier; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
