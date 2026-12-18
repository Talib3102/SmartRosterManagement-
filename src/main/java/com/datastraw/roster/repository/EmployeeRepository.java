package com.datastraw.roster.repository;

import com.datastraw.roster.model.Employee;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {
    List<Employee> findByActiveTrueOrderByEmployeeCodeAsc();
    List<Employee> findByPodIdOrderByEmployeeCodeAsc(Long podId);
    Optional<Employee> findByEmployeeCode(String employeeCode);
    Optional<Employee> findByEmail(String email);
}
