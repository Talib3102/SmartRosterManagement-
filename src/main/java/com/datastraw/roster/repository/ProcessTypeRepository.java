package com.datastraw.roster.repository;

import com.datastraw.roster.model.ProcessType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProcessTypeRepository extends JpaRepository<ProcessType, Long> {
    Optional<ProcessType> findByCode(String code);
}
