package com.datastraw.roster.repository;

import com.datastraw.roster.model.Brand;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BrandRepository extends JpaRepository<Brand, Long> {
    List<Brand> findByActiveTrueOrderByNameAsc();
    List<Brand> findByPodIdOrderByNameAsc(Long podId);
    Optional<Brand> findByCode(String code);
}
