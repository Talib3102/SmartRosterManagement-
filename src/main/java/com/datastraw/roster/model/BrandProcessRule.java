package com.datastraw.roster.model;

import com.datastraw.roster.model.enums.OperatingCalendar;
import jakarta.persistence.*;

@Entity
@Table(
        name = "brand_process_rules",
        uniqueConstraints = @UniqueConstraint(columnNames = {"brand_id", "process_type_id"})
)
public class BrandProcessRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "brand_id", nullable = false)
    private Brand brand;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "process_type_id", nullable = false)
    private ProcessType processType;

    @Enumerated(EnumType.STRING)
    @Column(name = "operating_calendar", nullable = false, length = 30)
    private OperatingCalendar operatingCalendar = OperatingCalendar.MON_TO_SAT_NO_HOLIDAYS;

    @Column(name = "min_staff_weekday", nullable = false)
    private int minStaffWeekday = 1;

    @Column(name = "min_staff_sunday", nullable = false)
    private int minStaffSunday = 1;

    @Column(name = "min_staff_holiday", nullable = false)
    private int minStaffHoliday = 1;

    @Column(nullable = false)
    private boolean active = true;

    public BrandProcessRule() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Brand getBrand() { return brand; }
    public void setBrand(Brand brand) { this.brand = brand; }

    public ProcessType getProcessType() { return processType; }
    public void setProcessType(ProcessType processType) { this.processType = processType; }

    public OperatingCalendar getOperatingCalendar() { return operatingCalendar; }
    public void setOperatingCalendar(OperatingCalendar operatingCalendar) { this.operatingCalendar = operatingCalendar; }

    public int getMinStaffWeekday() { return minStaffWeekday; }
    public void setMinStaffWeekday(int minStaffWeekday) { this.minStaffWeekday = minStaffWeekday; }

    public int getMinStaffSunday() { return minStaffSunday; }
    public void setMinStaffSunday(int minStaffSunday) { this.minStaffSunday = minStaffSunday; }

    public int getMinStaffHoliday() { return minStaffHoliday; }
    public void setMinStaffHoliday(int minStaffHoliday) { this.minStaffHoliday = minStaffHoliday; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
