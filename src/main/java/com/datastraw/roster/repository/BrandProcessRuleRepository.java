package com.datastraw.roster.repository;

import com.datastraw.roster.model.BrandProcessRule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BrandProcessRuleRepository extends JpaRepository<BrandProcessRule, Long> {
    List<BrandProcessRule> findByActiveTrue();
    List<BrandProcessRule> findByBrandId(Long brandId);
    Optional<BrandProcessRule> findByBrandIdAndProcessTypeId(Long brandId, Long processTypeId);
}
