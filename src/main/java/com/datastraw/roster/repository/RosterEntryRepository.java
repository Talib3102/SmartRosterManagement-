package com.datastraw.roster.repository;

import com.datastraw.roster.model.RosterEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface RosterEntryRepository extends JpaRepository<RosterEntry, Long> {
    List<RosterEntry> findByRosterIdOrderByEntryDateAsc(Long rosterId);
    List<RosterEntry> findByRosterIdAndEntryDate(Long rosterId, LocalDate date);
    List<RosterEntry> findByRosterIdAndEmployeeIdOrderByEntryDateAsc(Long rosterId, Long employeeId);
    Optional<RosterEntry> findByRosterIdAndEmployeeIdAndEntryDate(Long rosterId, Long employeeId, LocalDate date);
    void deleteByRosterId(Long rosterId);
}
