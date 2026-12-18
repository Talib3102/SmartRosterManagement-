package com.datastraw.roster.repository;

import com.datastraw.roster.model.LeaveRequest;
import com.datastraw.roster.model.enums.LeaveStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> {
    List<LeaveRequest> findAllByOrderByStartDateDesc();

    List<LeaveRequest> findByEmployeeIdOrderByStartDateDesc(Long employeeId);

    @Query("SELECT l FROM LeaveRequest l WHERE l.status = :status AND l.startDate <= :end AND l.endDate >= :start")
    List<LeaveRequest> findOverlapping(
            @Param("status") LeaveStatus status,
            @Param("start") LocalDate start,
            @Param("end") LocalDate end
    );
}
