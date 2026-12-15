package com.fsb.aistudyassistant.service;

import com.fsb.aistudyassistant.dto.Dtos.PomodoroRequest;
import com.fsb.aistudyassistant.entity.PomodoroSession;
import com.fsb.aistudyassistant.repository.PomodoroSessionRepository;
import com.fsb.aistudyassistant.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class PomodoroService {
    private final PomodoroSessionRepository repository;
    private final UserRepository userRepository;

    public PomodoroService(PomodoroSessionRepository repository, UserRepository userRepository) {
        this.repository = repository;
        this.userRepository = userRepository;
    }

    public void save(Long userId, PomodoroRequest r) {
        PomodoroSession s = new PomodoroSession();
        s.setUser(userRepository.getReferenceById(userId));
        s.setWorkDuration(r.workDuration());
        s.setBreakDuration(r.breakDuration());
        s.setCompleted(r.completed());
        s.setStartTime(r.startTime());
        s.setEndTime(r.endTime());
        repository.save(s);
    }
}
