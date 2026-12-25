package com.growthon.domain.session.repository;

import com.growthon.domain.session.entity.StudySession;
import com.growthon.domain.session.enums.SessionStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StudySessionRepository extends JpaRepository<StudySession, Long> {
    int countByDailyRecordId(Long dailyRecordId);

    List<StudySession> findAllByDailyRecordIdOrderBySessionSequenceAsc(Long dailyRecordId);

    // (자율 선택) 일일 기록에 특정 상태(Ex. IN_PROGRESS)인 교시가 있는지 확인
    boolean existsByDailyRecordIdAndStatus(Long dailyRecordId, SessionStatus status);
}
