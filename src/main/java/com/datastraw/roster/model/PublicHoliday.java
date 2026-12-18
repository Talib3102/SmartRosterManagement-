package com.datastraw.roster.model;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "public_holidays")
public class PublicHoliday {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "holiday_date", nullable = false, unique = true)
    private LocalDate holidayDate;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(name = "holiday_type", nullable = false, length = 30)
    private String holidayType = "NATIONAL";

    @Column(name = "holiday_year", nullable = false)
    private int year;

    public PublicHoliday() {}

    public PublicHoliday(LocalDate holidayDate, String name, String holidayType) {
        this.holidayDate = holidayDate;
        this.name = name;
        this.holidayType = holidayType;
        this.year = holidayDate.getYear();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public LocalDate getHolidayDate() { return holidayDate; }
    public void setHolidayDate(LocalDate holidayDate) {
        this.holidayDate = holidayDate;
        if (holidayDate != null) {
            this.year = holidayDate.getYear();
        }
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getHolidayType() { return holidayType; }
    public void setHolidayType(String holidayType) { this.holidayType = holidayType; }

    public int getYear() { return year; }
    public void setYear(int year) { this.year = year; }
}
