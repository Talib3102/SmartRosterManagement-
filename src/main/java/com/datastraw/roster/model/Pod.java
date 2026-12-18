package com.datastraw.roster.model;

import jakarta.persistence.*;

@Entity
@Table(name = "pods")
public class Pod {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 80)
    private String name;

    @Column(length = 255)
    private String description;

    @Column(name = "lead_employee_id")
    private Long leadEmployeeId;

    @Column(length = 20)
    private String color = "#4f46e5";

    public Pod() {}

    public Pod(String name, String description, String color) {
        this.name = name;
        this.description = description;
        this.color = color;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Long getLeadEmployeeId() { return leadEmployeeId; }
    public void setLeadEmployeeId(Long leadEmployeeId) { this.leadEmployeeId = leadEmployeeId; }

    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }
}
