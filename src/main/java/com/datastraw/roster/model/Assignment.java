package com.datastraw.roster.model;

import com.datastraw.roster.model.enums.ShiftType;
import jakarta.persistence.*;

@Entity
@Table(
        name = "assignments",
        uniqueConstraints = @UniqueConstraint(columnNames = {"employee_id", "brand_id", "process_type_id"})
)
public class Assignment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "brand_id", nullable = false)
    private Brand brand;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "process_type_id", nullable = false)
    private ProcessType processType;

    @Column(name = "primary_assignment", nullable = false)
    private boolean primaryAssignment = true;

    @Enumerated(EnumType.STRING)
    @Column(name = "shift_type", nullable = false, length = 20)
    private ShiftType shiftType = ShiftType.DAY;

    @Column(nullable = false)
    private boolean active = true;

    public Assignment() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Employee getEmployee() { return employee; }
    public void setEmployee(Employee employee) { this.employee = employee; }

    public Brand getBrand() { return brand; }
    public void setBrand(Brand brand) { this.brand = brand; }

    public ProcessType getProcessType() { return processType; }
    public void setProcessType(ProcessType processType) { this.processType = processType; }

    public boolean isPrimaryAssignment() { return primaryAssignment; }
    public void setPrimaryAssignment(boolean primaryAssignment) { this.primaryAssignment = primaryAssignment; }

    public ShiftType getShiftType() { return shiftType; }
    public void setShiftType(ShiftType shiftType) { this.shiftType = shiftType; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
