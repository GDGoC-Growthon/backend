package com.growthon.domain.record.repository;

import com.growthon.domain.record.entity.DailyRecord;
import com.growthon.domain.user.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface DailyRecordRepository extends JpaRepository<DailyRecord, Long> {
    Optional<DailyRecord> findByUserAndStudyDate(User user, LocalDate studyDate);

    // 특정 기간 내 전체 사용자의 모든 학습 기록 목록 조회
    List<DailyRecord> findAllByStudyDateBetween(LocalDate startDate, LocalDate endDate);

    // 특정 사용자의 특정 기간 내 모든 학습 기록 목록 조회
    List<DailyRecord> findAllByUserAndStudyDateBetween(User user, LocalDate startDate, LocalDate endDate);
}
