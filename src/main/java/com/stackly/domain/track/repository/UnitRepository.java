package com.stackly.domain.track.repository;

import com.stackly.domain.track.entity.Unit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UnitRepository extends JpaRepository<Unit, Long> {
    List<Unit> findByTrackIdOrderByOrderIndexAsc(Long trackId);
    int countByTrackId(Long trackId);
}
