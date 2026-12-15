package com.fsb.aistudyassistant.repository;

import com.fsb.aistudyassistant.entity.PomodoroSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PomodoroSessionRepository extends JpaRepository<PomodoroSession, Long> {
    List<PomodoroSession> findByUserIdAndCompletedTrue(Long userId);
}
