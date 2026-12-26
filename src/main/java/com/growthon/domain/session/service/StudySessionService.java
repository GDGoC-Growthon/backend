package com.growthon.domain.session.service;

import com.growthon.domain.award.service.UserAwardService;
import com.growthon.domain.inspection.entity.InspectionLog;
import com.growthon.domain.inspection.enums.InspectionResult;
import com.growthon.domain.inspection.enums.InspectionType;
import com.growthon.domain.inspection.repository.InspectionLogRepository;
import com.growthon.domain.record.entity.DailyRecord;
import com.growthon.domain.record.enums.DailyStatus;
import com.growthon.domain.record.enums.RoutineType;
import com.growthon.domain.record.repository.DailyRecordRepository;
import com.growthon.domain.session.dto.SessionDto.*;
import com.growthon.domain.session.entity.StudySession;
import com.growthon.domain.session.enums.SessionStatus;
import com.growthon.domain.session.entity.SessionRule;
import com.growthon.domain.session.repository.StudySessionRepository;
import com.growthon.domain.user.entity.User;
import com.growthon.global.exception.BadRequestException;
import com.growthon.global.exception.ErrorCode;
import com.growthon.global.exception.ForbiddenException;
import com.growthon.global.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StudySessionService {

    private static final int MAX_TOILET_SECONDS = 300;          // 화장실 허용 시간 (5분)
    private static final int INSPECTION_MARGIN_SECONDS = 180;   // 시작 직후 / 끝나기 직전 3분은 점검 안 함

    private final StudySessionRepository studySessionRepository;
    private final DailyRecordRepository dailyRecordRepository;
    private final InspectionLogRepository inspectionLogRepository;
    private final UserAwardService userAwardService;

    // ===== 교시 시작 =====
    @Transactional
    public StartResponse startSession(Long userId, StartRequest request) {
        DailyRecord dailyRecord = dailyRecordRepository.findById(request.getDailyRecordId())
                .orElseThrow(() -> new NotFoundException(ErrorCode.DAILY_RECORD_NOT_FOUND));

        if (!dailyRecord.isOwnedBy(userId)) {
            throw new ForbiddenException(ErrorCode.NOT_MY_RECORD);
        }

        validateCanStart(dailyRecord, request.isSelfStudy());

        // 요청에 루틴이 있으면 그걸(자율 교시의 "한 교시 더"/"짧게 한 교시"), 없으면 시간표의 루틴
        RoutineType routine = (request.getRoutineType() != null)
                ? request.getRoutineType() : dailyRecord.getRoutineType();  // 삼항 연산자 사용
        SessionRule rule = SessionRule.of(routine);

        int sessionSequence = studySessionRepository.countByDailyRecordId(dailyRecord.getId()) + 1; // 오늘 몇 번째로 시작한 교시인지 확인(그만한 교시 포함)
        // getNextPeriodNumber()와 같은 기준(완료 교시 + 단위). 단, 이 교시의 실제 루틴으로 계산
        double periodNumber = dailyRecord.getCompletedPeriods() + rule.periodUnit();  // 화면에 보이는 교시 번호 (Ex. 완료 1.0 + 단축 0.5 = 2.5교시)
        LocalDateTime now = LocalDateTime.now();

        StudySession session = StudySession.builder()
                .dailyRecord(dailyRecord)
                .sessionSequence(sessionSequence)
                .periodUnit(rule.periodUnit())
                .isSelfStudy(request.isSelfStudy())
                .routineType(routine)
                .studyMode(request.getStudyMode())
                .status(SessionStatus.IN_PROGRESS)
                .startedAt(now)                     // 서버 시각으로 저장 -> 나중에 그만하기 시간을 계산할 때 이 값을 사용
                .build();
        studySessionRepository.save(session);      // 새 객체이기 때문에 save() 필수

        List<ScheduledInspectionInfo> scheduledInfos =
                createRandomInspections(session, rule.durationSeconds(), rule.inspectionCount());    // 불시점검 예약 + 응답

        return StartResponse.builder()
                .sessionId(session.getId())
                .sessionSequence(sessionSequence)
                .periodNumber(periodNumber)
                .periodUnit(rule.periodUnit())
                .isSelfStudy(session.isSelfStudy())
                .studyMode(session.getStudyMode())
                .durationSeconds(rule.durationSeconds())
                .remainingToiletChances(dailyRecord.getRemainingToiletChances())
                .startedAt(now)
                .scheduledInspections(scheduledInfos)
                .build();
    }

    private List<ScheduledInspectionInfo> createRandomInspections(StudySession session, int durationSeconds, int count) {
        List<ScheduledInspectionInfo> list = new ArrayList<>();
        int minSec = INSPECTION_MARGIN_SECONDS;                        // 180초
        int maxSec = durationSeconds - INSPECTION_MARGIN_SECONDS;      // 정규 3000 - 180 = 2820초

        for (int i = 0; i < count; i++) {
            int randomSecond = ThreadLocalRandom.current().nextInt(minSec, maxSec + 1);   // nextInt(a, b) : a 이상 b 미만 -> 끝 값 포함시키기 위해 1을 더함
            InspectionLog inspection = InspectionLog.builder()                                   // ThreadLocalRandom : 여러 요청이 동시에 와도 서로 기다리지 않는 랜덤 생성기
                    .studySession(session)
                    .inspectionType(InspectionType.RANDOM_CALL)
                    .scheduledSecond(randomSecond)
                    .result(InspectionResult.PENDING)
                    .build();
            inspectionLogRepository.save(inspection);

            list.add(ScheduledInspectionInfo.builder()
                    .inspectionId(inspection.getId())
                    .scheduledSecond(randomSecond)
                    .build());
        }
        list.sort(Comparator.comparingInt(ScheduledInspectionInfo::getScheduledSecond));  // 랜덤이라 순서가 섞일 수 있기 때문에 빨리 오는 점검부터 정렬해서 반환
        return list;
    }

    // ===== 공부 모드 변경 =====
    @Transactional
    public ChangeModeResponse changeMode(Long userId, Long sessionId, ChangeModeRequest request) {
        StudySession session = getMySession(sessionId, userId);   // 내 교시 확인 -> 진행 중 확인 -> 변경
        checkInProgress(session);

        session.changeStudyMode(request.getStudyMode());

        return ChangeModeResponse.builder()
                .sessionId(session.getId())
                .studyMode(session.getStudyMode())
                .build();
    }

    // ===== 화장실 시작 =====
    @Transactional
    public ToiletStartResponse startToilet(Long userId, Long sessionId) {
        StudySession session = getMySession(sessionId, userId);
        checkInProgress(session);

        if (session.isOnToilet()) {
            throw new BadRequestException(ErrorCode.ALREADY_ON_TOILET);
        }

        DailyRecord dailyRecord = session.getDailyRecord();
        if (dailyRecord.getRemainingToiletChances() <= 0) {
            throw new BadRequestException(ErrorCode.NO_TOILET_CHANCE);
        }

        LocalDateTime now = LocalDateTime.now();
        dailyRecord.useToiletChance();     // 기회 0, 충전 카운트 0
        session.startToilet(now);          // 화장실 시작 시각 저장 -> 응답의 maxAllowedSeconds(300) 프론트가 반환

        return ToiletStartResponse.builder()
                .sessionId(session.getId())
                .toiletStartedAt(now)
                .maxAllowedSeconds(MAX_TOILET_SECONDS)
                .remainingToiletChances(dailyRecord.getRemainingToiletChances())
                .build();
    }

    // ===== 화장실 복귀 =====
    @Transactional
    public ToiletEndResponse endToilet(Long userId, Long sessionId) {
        StudySession session = getMySession(sessionId, userId);
        if (!session.isOnToilet()) {
            throw new BadRequestException(ErrorCode.NOT_ON_TOILET);
        }

        LocalDateTime now = LocalDateTime.now();
        int awaySeconds = (int) Duration.between(session.getToiletStartedAt(), now).getSeconds();
        int addedAwayMinutes = (int) Math.ceil(awaySeconds / 60.0);  // 60.0으로 나누는 이유 : 370 / 60 -> 정수끼리라 6이 반환되기 때문에 올림이 안됨. -> 60.0으로 나눠야 6.16 반환 -> 7로 올릴 수 있음
        boolean overtime = awaySeconds > MAX_TOILET_SECONDS;

        DailyRecord dailyRecord = session.getDailyRecord();
        if (overtime) {
            dailyRecord.increaseWarningCount();          // 5분 넘길 시 불시점검 적발과 똑같이 경고

            // 적발 시 연속 기록 초기화
            session.updateHasWarning();
            dailyRecord.getUser().resetNoWarningPeriods();
        }
        session.endToilet(addedAwayMinutes);

        return ToiletEndResponse.builder()
                .sessionId(session.getId())
                .awaySeconds(awaySeconds)
                .awayMinutes(session.getAwayMinutes())
                .isOvertime(overtime)
                .warningCount(dailyRecord.getWarningCount())
                .build();
    }

    // ===== 교시 종료 (완주) =====
    @Transactional
    public CompleteResponse completeSession(Long userId, Long sessionId) {
        StudySession session = getMySession(sessionId, userId);   // 내 교시인지 확인 -> 수업 중인지 확인 -> 자리비움 상태 유무 확인
        checkInProgress(session);
        checkNotOnToilet(session);   // 자리 비움 중에는 타이머가 멈춰 있으므로 종료 불가

        LocalDateTime now = LocalDateTime.now();

        // 일시정지 정책: 완주 시 루틴의 인정 분 전체 인정 (정규 50 / 단축 25)
        int recognizedFocusMinutes = SessionRule.of(session.getRoutineType()).focusMinutes();
        session.complete(recognizedFocusMinutes, now);

        DailyRecord dailyRecord = session.getDailyRecord();
        dailyRecord.addCompletedSession(session.getPeriodUnit(), recognizedFocusMinutes, session.getAwayMinutes());

        User user = dailyRecord.getUser();
        user.addTotalStudyMinutes(recognizedFocusMinutes);

        // 일반 교시이고, 아직 점심 전이고, 목표를 채웠을 때 → true 반환 | 프론트가 이 값을 보고 점심시간 화면으로 넘어가짐(점심 API로 이어짐)
        boolean isLunchTimeNext = !session.isSelfStudy()
                && !dailyRecord.isLunchCompleted()
                && isTargetReached(dailyRecord);

        // 적발 없이 교시 종료 시 연속 기록 +1
        if (!session.isHasWarning()) {
            user.increaseNoWarningPeriods();
        }

        // 정규 교시 완료 시 출석 인정
        if (!session.isSelfStudy()) {
            user.updateAttendance(dailyRecord.getStudyDate());
        }

        // 상장 조건 검사 및 지급
        userAwardService.checkAndGrantAwards(user, dailyRecord);

        int breakSeconds = SessionRule.of(session.getRoutineType()).breakSeconds();

        return CompleteResponse.builder()
                .sessionId(session.getId())
                .status(session.getStatus())
                .focusMinutes(recognizedFocusMinutes)
                .awayMinutes(session.getAwayMinutes())
                .completedPeriods(dailyRecord.getCompletedPeriods())
                .targetPeriods(dailyRecord.getTargetPeriods())
                .todayFocusMinutes(dailyRecord.getTodayFocusMinutes())
                .remainingToiletChances(dailyRecord.getRemainingToiletChances())
                .isLunchTimeNext(isLunchTimeNext)
                .breakSeconds(breakSeconds)
                .endedAt(now)
                .build();
    }

    // ===== 교시 그만하기 (일반 교시 / 자율 교시 공통) =====
    // 교시만 정리하고, 출석 상태(GO_HOME / EARLY_LEAVE)는 하교 API가 처리
    @Transactional
    public StopResponse stopSession(Long userId, Long sessionId, StopRequest request) {
        StudySession session = getMySession(sessionId, userId);
        checkInProgress(session);
        checkNotOnToilet(session);

        LocalDateTime now = LocalDateTime.now();

        // 서버 시간으로 최대값을 제한
        int recognizedFocusMinutes = calculateStopMinutes(session, request.getElapsedFocusMinutes(), now);
        session.stop(recognizedFocusMinutes, now);

        DailyRecord dailyRecord = session.getDailyRecord();
        // 완주가 아니므로 교시 수는 올리지 않고(0.0) 공부한 분만 반영
        dailyRecord.addCompletedSession(0.0, recognizedFocusMinutes, session.getAwayMinutes());

        User user = dailyRecord.getUser();
        user.addTotalStudyMinutes(recognizedFocusMinutes);

        // 완주가 아니므로 연속 기록(+1)과 출석 인정은 하지 않음
        // 공부 시간이 늘었으니 상장 조건은 검사 (예: 누적 공부 시간 상장)
        userAwardService.checkAndGrantAwards(user, dailyRecord);

        int breakSeconds = SessionRule.of(session.getRoutineType()).breakSeconds();

        return StopResponse.builder()
                .sessionId(session.getId())
                .dailyRecordId(dailyRecord.getId())
                .status(session.getStatus())
                .focusMinutes(recognizedFocusMinutes)
                .todayFocusMinutes(dailyRecord.getTodayFocusMinutes())
                .completedPeriods(dailyRecord.getCompletedPeriods())
                .breakSeconds(breakSeconds)
                .endedAt(now)
                .build();
    }

    // 교시 시작 조건 (DailyRecord 상태 기준)
    private void validateCanStart(DailyRecord dailyRecord, boolean isSelfStudy) {
        // 하교(GO_HOME), 조퇴(EARLY_LEAVE), 낮잠 강제 하교(FORCED_LEAVE)면 불가 → 시간표를 다시 설정하면 ATTENDING으로 돌아옴
        if (dailyRecord.getStatus() != DailyStatus.ATTENDING) {      // 하교 / 조퇴 / 강제하교 상태인지 확인
            throw new BadRequestException(ErrorCode.NOT_ATTENDING);
        }
        // 교시는 한 번에 하나
        if (studySessionRepository.existsByDailyRecordIdAndStatus(dailyRecord.getId(), SessionStatus.IN_PROGRESS)) {
            throw new BadRequestException(ErrorCode.SESSION_ALREADY_IN_PROGRESS);
        }

        boolean targetReached = isTargetReached(dailyRecord);

        // 목표를 다 채운 뒤에는 일반 교시 불가 (점심 → 자율 선택으로 진행)
        if (!isSelfStudy && targetReached) {
            throw new BadRequestException(ErrorCode.TARGET_ALREADY_REACHED);
        }
        // 자율 교시는 "목표 달성 + 점심시간 끝" 이후에만 (유저플로우: 목표 → 점심 → 자율 선택)
        if (isSelfStudy && !(targetReached && dailyRecord.isLunchCompleted())) {
            throw new BadRequestException(ErrorCode.SELF_STUDY_NOT_AVAILABLE);
        }
    }

    private boolean isTargetReached(DailyRecord dailyRecord) {               // 하는 일 : 완료 교시 > 목표 교시 | 쓰는 곳 : 시작 조건, 점심 판단
        return dailyRecord.getCompletedPeriods() >= dailyRecord.getTargetPeriods();
    }

    // 교시를 찾고, 내 교시인지까지 확인
    private StudySession getMySession(Long sessionId, Long userId) {       // 하는 일 : 교시 찾기 + 내 것인지 | 쓰는 곳 : 시작 빼고 전부
        StudySession session = studySessionRepository.findById(sessionId)
                .orElseThrow(() -> new NotFoundException(ErrorCode.SESSION_NOT_FOUND));
        if (!session.isOwnedBy(userId)) {
            throw new ForbiddenException(ErrorCode.NOT_MY_RECORD);
        }
        return session;
    }

    private void checkInProgress(StudySession session) {         // 하는 일 : 진행 중인지 | 쓰는 곳 : 모드 변경, 화장실, 완주, 그만하기
        if (!session.isInProgress()) {
            throw new BadRequestException(ErrorCode.SESSION_ALREADY_ENDED);
        }
    }

    // 자리 비움 중에는 교시 타이머가 일시정지 상태 → 종료/그만하기 불가
    private void checkNotOnToilet(StudySession session) {     // 하는 일 : 화장실 중이 아닌지 | 쓰는 곳 : 완주, 그만하기
        if (session.isOnToilet()) {
            throw new BadRequestException(ErrorCode.ON_TOILET_CANNOT_END);
        }
    }

    // 그만하기 인정 분 = min(프론트 값, 실제 흐른 분 - 자리 비운 분, 루틴 최대 분), 0 미만이면 0
    // (자리 비운 시간은 타이머가 멈춰 있던 시간이라 빼야 프론트 타이머와 같은 기준이 됨)
    private int calculateStopMinutes(StudySession session, int requestedMinutes, LocalDateTime now) {   // 하는 일 : 그만하기 인정 시간 | 쓰는 곳 : 그만하기
        long passedMinutes = Duration.between(session.getStartedAt(), now).toMinutes();
        long maxMinutes = Math.min(passedMinutes - session.getAwayMinutes(),
                SessionRule.of(session.getRoutineType()).focusMinutes());
        return (int) Math.max(0, Math.min(requestedMinutes, maxMinutes));
    }
}
