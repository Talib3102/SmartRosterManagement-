package com.datastraw.roster.repository;

import com.datastraw.roster.model.RosterChangeLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RosterChangeLogRepository extends JpaRepository<RosterChangeLog, Long> {
    List<RosterChangeLog> findByRosterIdOrderByCreatedAtDesc(Long rosterId);
    List<RosterChangeLog> findTop30ByOrderByCreatedAtDesc();
}
