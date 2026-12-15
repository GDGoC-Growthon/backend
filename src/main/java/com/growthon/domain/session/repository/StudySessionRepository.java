package com.growthon.domain.session.repository;

import com.growthon.domain.session.entity.StudySession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StudySessionRepository extends JpaRepository<StudySession, Long> {
    int countByDailyRecordId(Long dailyRecordId);
    List<StudySession> findAllByDailyRecordIdOrderBySessionSequenceAsc(Long dailyRecordId);
}
