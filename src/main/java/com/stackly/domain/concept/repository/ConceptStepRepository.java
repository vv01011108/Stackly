package com.stackly.domain.concept.repository;

import com.stackly.domain.concept.entity.ConceptStep;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ConceptStepRepository extends JpaRepository<ConceptStep, Long> {
    List<ConceptStep> findByConceptIdOrderByStepOrderAsc(Long conceptId);
}
