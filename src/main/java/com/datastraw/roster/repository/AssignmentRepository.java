package com.datastraw.roster.repository;

import com.datastraw.roster.model.Assignment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AssignmentRepository extends JpaRepository<Assignment, Long> {
    List<Assignment> findByActiveTrue();
    List<Assignment> findByEmployeeIdAndActiveTrue(Long employeeId);
    List<Assignment> findByBrandIdAndActiveTrue(Long brandId);
    List<Assignment> findByProcessTypeIdAndActiveTrue(Long processTypeId);
    Optional<Assignment> findByEmployeeIdAndBrandIdAndProcessTypeId(Long employeeId, Long brandId, Long processTypeId);
    void deleteByBrandId(Long brandId);
    void deleteByEmployeeId(Long employeeId);
}
