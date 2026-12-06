package com.example.growthon.domain.inspection.repository;

import com.example.growthon.domain.inspection.entity.InspectionLog;
import com.example.growthon.domain.inspection.enums.InspectionResult;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InspectionLogRepository extends JpaRepository<InspectionLog, Long> {
    List<InspectionLog> findAllByStudySessionId(Long studySessionId);
    int countByStudySessionDailyRecordIdAndResult(Long dailyRecordId, InspectionResult result);
}
