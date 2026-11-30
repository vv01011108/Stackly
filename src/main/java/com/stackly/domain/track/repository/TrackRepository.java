package com.stackly.domain.track.repository;

import com.stackly.domain.track.entity.Track;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TrackRepository extends JpaRepository<Track, Long> {
    List<Track> findAllByOrderByOrderIndexAsc();
}
