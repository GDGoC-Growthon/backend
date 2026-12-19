package com.growthon.domain.inspection.service;

import com.growthon.domain.inspection.dto.InspectionDto.*;
import com.growthon.domain.inspection.entity.InspectionLog;
import com.growthon.domain.inspection.enums.InspectionResult;
import com.growthon.domain.inspection.enums.PenaltyType;
import com.growthon.domain.inspection.repository.InspectionLogRepository;
import com.growthon.domain.record.entity.DailyRecord;
import com.growthon.domain.session.entity.StudySession;
import com.growthon.domain.session.repository.StudySessionRepository;
import com.growthon.global.exception.CustomException;
import com.growthon.global.exception.ErrorCode;
import com.growthon.global.exception.ForbiddenException;
import com.growthon.global.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class InspectionService {

    private static final String COPY_SENTENCE = "공부 중에 딴짓하지 않겠습니다.";
    private static final int COPY_REPEAT_COUNT = 3;

    private final InspectionLogRepository inspectionLogRepository;
    private final StudySessionRepository studySessionRepository;

    // ===== 불시점검 통과 =====
    @Transactional
    public PassResponse passInspection(Long userId, Long inspectionId) {
        InspectionLog inspection = getMyInspection(inspectionId, userId);   // [개선 1]
        inspection.pass();

        return PassResponse.builder()
                .inspectionId(inspection.getId())
                .result(inspection.getResult())
                .build();
    }

    // ===== 불시점검 적발 =====
    @Transactional
    public FailResponse failInspection(Long userId, Long sessionId, FailRequest request) {
        StudySession session = studySessionRepository.findById(sessionId)
                .orElseThrow(() -> new NotFoundException(ErrorCode.SESSION_NOT_FOUND));
        if (!session.isOwnedBy(userId)) {                                    // [개선 1]
            throw new ForbiddenException(ErrorCode.NOT_MY_RECORD);
        }

        // 예약된 호명 점검이면 먼저 찾아 둠 (경고를 올리기 전에 확인해야 잘못된 요청에서 경고가 안 올라감)
        InspectionLog scheduled = null;
        if (request.getInspectionId() != null) {
            scheduled = getMyInspection(request.getInspectionId(), userId);
            // [개선 1] 다른 교시의 점검 ID를 넣는 경우 막기
            if (!scheduled.getStudySession().getId().equals(sessionId)) {
                throw new CustomException(ErrorCode.INSPECTION_SESSION_MISMATCH);
            }
        }

        DailyRecord dailyRecord = session.getDailyRecord();
        dailyRecord.increaseWarningCount();

        // 적발 시 연속 기록 초기화
        session.updateHasWarning();
        dailyRecord.getUser().resetNoWarningPeriods();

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

        InspectionLog inspection;
        if (scheduled != null) {
            // 호명에 응답하지 못함 → 예약해 둔 기록을 적발로 변경
            scheduled.fail(penaltyType);
            inspection = scheduled;
        } else {
            // 탭 이탈 실시간 적발 → 새 기록 생성
            inspection = InspectionLog.builder()
                    .studySession(session)
                    .inspectionType(request.getInspectionType())
                    .result(InspectionResult.FAILED)
                    .penaltyType(penaltyType)
                    .build();
            inspectionLogRepository.save(inspection);
        }

        return FailResponse.builder()
                .inspectionId(inspection.getId())
                .inspectionType(inspection.getInspectionType())
                .result(inspection.getResult())
                .warningCount(dailyRecord.getWarningCount())
                .penaltyType(penaltyType)
                .copySentences(copySentences)
                .build();
    }

    // ===== 깜지 벌칙 완료 =====
    @Transactional
    public PenaltyCompleteResponse completePenalty(Long userId, Long inspectionId) {
        InspectionLog inspection = getMyInspection(inspectionId, userId);   // [개선 1]
        inspection.completePenalty();

        return PenaltyCompleteResponse.builder()
                .inspectionId(inspection.getId())
                .penaltyCompleted(inspection.isPenaltyCompleted())
                .build();
    }

    // [개선 1] 점검 기록을 찾고, 내 기록인지 확인 (점검 → 교시 → 하루 기록 → 사용자)
    private InspectionLog getMyInspection(Long inspectionId, Long userId) {
        InspectionLog inspection = inspectionLogRepository.findById(inspectionId)
                .orElseThrow(() -> new NotFoundException(ErrorCode.INSPECTION_NOT_FOUND));
        if (!inspection.getStudySession().isOwnedBy(userId)) {
            throw new ForbiddenException(ErrorCode.NOT_MY_RECORD);
        }
        return inspection;
    }
}
