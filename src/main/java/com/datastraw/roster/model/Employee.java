package com.datastraw.roster.model;

import com.datastraw.roster.model.enums.EmployeeRole;
import com.datastraw.roster.model.enums.ShiftType;
import jakarta.persistence.*;
import java.time.DayOfWeek;

@Entity
@Table(name = "employees")
public class Employee {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "employee_code", nullable = false, unique = true, length = 20)
    private String employeeCode;

    @Column(name = "full_name", nullable = false, length = 100)
    private String fullName;

    @Column(nullable = false, unique = true, length = 120)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EmployeeRole role = EmployeeRole.AGENT;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "pod_id", nullable = false)
    private Pod pod;

    @Enumerated(EnumType.STRING)
    @Column(name = "preferred_weekly_off", length = 15)
    private DayOfWeek preferredWeeklyOff;

    @Enumerated(EnumType.STRING)
    @Column(name = "secondary_weekly_off", length = 15)
    private DayOfWeek secondaryWeeklyOff;

    @Column(name = "weekly_off_count", nullable = false)
    private int weeklyOffCount = 1;

    @Enumerated(EnumType.STRING)
    @Column(name = "shift_type", nullable = false, length = 20)
    private ShiftType shiftType = ShiftType.DAY;

    @Column(length = 255)
    private String skills;

    @Column(nullable = false)
    private boolean active = true;

    public Employee() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getEmployeeCode() { return employeeCode; }
    public void setEmployeeCode(String employeeCode) { this.employeeCode = employeeCode; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public EmployeeRole getRole() { return role; }
    public void setRole(EmployeeRole role) { this.role = role; }

    public Pod getPod() { return pod; }
    public void setPod(Pod pod) { this.pod = pod; }

    public DayOfWeek getPreferredWeeklyOff() { return preferredWeeklyOff; }
    public void setPreferredWeeklyOff(DayOfWeek preferredWeeklyOff) { this.preferredWeeklyOff = preferredWeeklyOff; }

    public DayOfWeek getSecondaryWeeklyOff() { return secondaryWeeklyOff; }
    public void setSecondaryWeeklyOff(DayOfWeek secondaryWeeklyOff) { this.secondaryWeeklyOff = secondaryWeeklyOff; }

    public int getWeeklyOffCount() { return weeklyOffCount; }
    public void setWeeklyOffCount(int weeklyOffCount) { this.weeklyOffCount = weeklyOffCount; }

    public ShiftType getShiftType() { return shiftType; }
    public void setShiftType(ShiftType shiftType) { this.shiftType = shiftType; }

    public String getSkills() { return skills; }
    public void setSkills(String skills) { this.skills = skills; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
