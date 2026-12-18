package com.datastraw.roster.repository;

import com.datastraw.roster.model.Pod;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PodRepository extends JpaRepository<Pod, Long> {
    Optional<Pod> findByName(String name);
}
