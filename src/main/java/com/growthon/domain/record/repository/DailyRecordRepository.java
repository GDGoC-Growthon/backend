package com.growthon.domain.record.repository;

import com.growthon.domain.record.entity.DailyRecord;
import com.growthon.domain.user.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Optional;

public interface DailyRecordRepository extends JpaRepository<DailyRecord, Long> {
    Optional<DailyRecord> findByUserAndStudyDate(User user, LocalDate studyDate);
    Optional<DailyRecord> findByUserAndId(User user, Long id);
}
