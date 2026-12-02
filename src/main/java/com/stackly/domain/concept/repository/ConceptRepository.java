package com.stackly.domain.concept.repository;

import com.stackly.domain.concept.entity.Concept;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ConceptRepository extends JpaRepository<Concept, Long> {
    List<Concept> findByUnitIdOrderByOrderIndexAsc(Long unitId);
    int countByUnitId(Long unitId);
}
