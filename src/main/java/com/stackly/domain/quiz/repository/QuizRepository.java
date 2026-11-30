package com.stackly.domain.quiz.repository;

import com.stackly.domain.quiz.entity.Quiz;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface QuizRepository extends JpaRepository<Quiz, Long> {
    List<Quiz> findByConceptId(Long conceptId);
}
