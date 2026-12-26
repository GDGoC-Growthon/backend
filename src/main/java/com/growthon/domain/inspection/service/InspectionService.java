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

@Service                            // 서비스 클래스라고 Spring에 알려주는 어노테이션
@RequiredArgsConstructor            // final 필드를 받는 생성자를 Lombok이 생성 -> Repository가 생성자 주입으로 들어옴
@Transactional(readOnly = true)     // 이 클래서의 메서드는 기본적으로 읽기 전용이라는 뜻 -> 값을 바꾸는 메서드에만 이 어노테이션을 붙임
public class InspectionService {

    private static final String COPY_SENTENCE = "공부 중에 딴짓하지 않겠습니다.";       // static final : 클래스에 하나만 있고, 바뀌지 않는 값  -> 상수
    private static final int COPY_REPEAT_COUNT = 3;

    private final InspectionLogRepository inspectionLogRepository;            // DB에서 점검 기록과 교시를 꺼내오는 도구. final이라 한 번 들어오면 안 바뀜
    private final StudySessionRepository studySessionRepository;

    // ===== 불시점검 통과 =====
    @Transactional
    public PassResponse passInspection(Long userId, Long inspectionId) {
        InspectionLog inspection = getMyInspection(inspectionId, userId);    // getMyInspection()으로 점검 기록을 찾고 내 것인지 확인
        inspection.pass();

        return PassResponse.builder()                            // 응답 DTO를 빌더로 만들어서 점검 ID와 결과를 반환
                .inspectionId(inspection.getId())
                .result(inspection.getResult())
                .build();
    }

    // ===== 불시점검 적발 =====
    @Transactional
    public FailResponse failInspection(Long userId, Long sessionId, FailRequest request) {
        StudySession session = studySessionRepository.findById(sessionId)               // findById()는 Optional을 반환 -> 없으면 orElsethorwfh 404(Study_002) 반환
                .orElseThrow(() -> new NotFoundException(ErrorCode.SESSION_NOT_FOUND));
        if (!session.isOwnedBy(userId)) {                                              // 내 교시가 아닐 시 403
            throw new ForbiddenException(ErrorCode.NOT_MY_RECORD);
        }

        // 예약된 호명 점검이면 먼저 찾아 둠 (경고를 올리기 전에 확인해야 잘못된 요청에서 경고가 안 올라감)
        InspectionLog scheduled = null;
        if (request.getInspectionId() != null) {
            scheduled = getMyInspection(request.getInspectionId(), userId);
            // 다른 교시의 점검 ID를 넣는 경우 막기
            if (!scheduled.getStudySession().getId().equals(sessionId)) {          // Long끼리 비교할 땐 '=='이 아닌 .equals() 사용
                throw new CustomException(ErrorCode.INSPECTION_SESSION_MISMATCH);
            }
        }

        DailyRecord dailyRecord = session.getDailyRecord();
        dailyRecord.increaseWarningCount();

        // 적발 시 연속 기록 초기화
        session.updateHasWarning();
        dailyRecord.getUser().resetNoWarningPeriods();

        // 이번 등교 기준 불시점검 실패 횟수 (다시 등교하면 0부터)
        int failedInspectionCount = dailyRecord.increaseInspectionFailCount();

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
            inspection = scheduled;             // 이미 DB에 있는 기록이기 때문에 fail()만 부르면 변경 감지로 저장
        } else {
            // 탭 이탈 실시간 적발 → 새 기록 생성
            inspection = InspectionLog.builder()                 // 새 객체이기 때문에 save()를 꼭 불러야 DB에 저장됨.
                    .studySession(session)                       // 변경 감지는 이미 DB에서 꺼낸 객체에만 적용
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
        InspectionLog inspection = getMyInspection(inspectionId, userId);   // 내 점검인지 확인 후 penaltyCompleted = true로 변경 -> 변경 감지로 저장
        inspection.completePenalty();

        return PenaltyCompleteResponse.builder()
                .inspectionId(inspection.getId())
                .penaltyCompleted(inspection.isPenaltyCompleted())
                .build();
    }

    // 도우미 메서드 | 점검 기록을 찾고, 내 기록인지 확인 (점검 → 교시 → 하루 기록 → 사용자)
    private InspectionLog getMyInspection(Long inspectionId, Long userId) {                 // private이기 때문에 이 클래스 안에서만 사용
        InspectionLog inspection = inspectionLogRepository.findById(inspectionId)           // 통과, 적발, 깜지 완료에서 세번 쓰는 같은 코드를 한 곳에 모음
                .orElseThrow(() -> new NotFoundException(ErrorCode.INSPECTION_NOT_FOUND));
        if (!inspection.getStudySession().isOwnedBy(userId)) {
            throw new ForbiddenException(ErrorCode.NOT_MY_RECORD);
        }
        return inspection;
    }
}
