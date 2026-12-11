package com.example.growthon.domain.inspection.service;

import com.example.growthon.domain.inspection.dto.InspectionDto.*;
import com.example.growthon.domain.inspection.entity.InspectionLog;
import com.example.growthon.domain.inspection.enums.InspectionResult;
import com.example.growthon.domain.inspection.enums.PenaltyType;
import com.example.growthon.domain.inspection.repository.InspectionLogRepository;
import com.example.growthon.domain.record.entity.DailyRecord;
import com.example.growthon.domain.session.entity.StudySession;
import com.example.growthon.domain.session.repository.StudySessionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class InspectionService {

    private final InspectionLogRepository inspectionLogRepository;
    private final StudySessionRepository studySessionRepository;

    private static final String COPY_SENTENCE = "공부 중에 딴짓하지 않겠습니다.";
    private static final int COPY_REPEAT_COUNT = 3; // 반복 횟수 (원하는 횟수로 변경 가능)

    @Transactional
    public PassResponse passInspection(Long inspectionId) {
        InspectionLog log = inspectionLogRepository.findById(inspectionId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 불시점검 기록입니다."));
        log.pass();

        return PassResponse.builder()
                .inspectionId(log.getId())
                .result(log.getResult())
                .build();
    }

    @Transactional
    public FailResponse failInspection(Long sessionId, FailRequest request) {
        StudySession session = studySessionRepository.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 교시 세션입니다."));

        DailyRecord dailyRecord = session.getDailyRecord();
        dailyRecord.increaseWarningCount();

        int failedInspectionCount = inspectionLogRepository
                .countByStudySessionDailyRecordIdAndResult(dailyRecord.getId(), InspectionResult.FAILED) + 1;

        PenaltyType penaltyType;
        List<String> copySentences;

        if (failedInspectionCount == 1) {
            penaltyType = PenaltyType.WARNING;
            copySentences = Collections.emptyList();
        } else {
            penaltyType = PenaltyType.COPY_TEXT;
            copySentences = Collections.nCopies(COPY_REPEAT_COUNT, COPY_SENTENCE);
        }

        InspectionLog log;
        if (request.getInspectionId() != null) {
            log = inspectionLogRepository.findById(request.getInspectionId())
                    .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 불시점검 기록입니다."));
            log.fail(penaltyType);
        } else {
            log = InspectionLog.builder()
                    .studySession(session)
                    .inspectionType(request.getInspectionType())
                    .result(InspectionResult.FAILED)
                    .penaltyType(penaltyType)
                    .build();
            inspectionLogRepository.save(log);
        }

        return FailResponse.builder()
                .inspectionId(log.getId())
                .inspectionType(log.getInspectionType())
                .result(log.getResult())
                .warningCount(dailyRecord.getWarningCount())
                .penaltyType(penaltyType)
                .copySentences(copySentences)
                .build();
    }

    @Transactional
    public PenaltyCompleteResponse completePenalty(Long inspectionId) {
        InspectionLog log = inspectionLogRepository.findById(inspectionId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 불시점검 기록입니다."));

        log.completePenalty();

        return PenaltyCompleteResponse.builder()
                .inspectionId(log.getId())
                .penaltyCompleted(log.isPenaltyCompleted())
                .build();
    }
}
