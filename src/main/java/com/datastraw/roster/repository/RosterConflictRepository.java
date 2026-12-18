package com.datastraw.roster.repository;

import com.datastraw.roster.model.RosterConflict;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RosterConflictRepository extends JpaRepository<RosterConflict, Long> {
    List<RosterConflict> findByRosterIdOrderByConflictDateAscSeverityAsc(Long rosterId);
    void deleteByRosterId(Long rosterId);
}
