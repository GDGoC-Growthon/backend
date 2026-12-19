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
import com.growthon.domain.session.repository.StudySessionRepository;
import com.growthon.domain.user.entity.User;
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

    private final StudySessionRepository studySessionRepository;
    private final DailyRecordRepository dailyRecordRepository;
    private final InspectionLogRepository inspectionLogRepository;
    private final UserAwardService userAwardService;

    @Transactional
    public StartResponse startSession(StartRequest request) {
        DailyRecord dailyRecord = dailyRecordRepository.findById(request.getDailyRecordId())
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 일일 기록입니다."));

        RoutineType appliedRoutine = (request.getRoutineType() != null)
                ? request.getRoutineType()
                : dailyRecord.getRoutineType();

        double periodUnit = (appliedRoutine == RoutineType.REGULAR) ? 1.0 : 0.5;
        int durationSeconds = (appliedRoutine == RoutineType.REGULAR) ? 3000 : 1500;
        int periodNumber = studySessionRepository.countByDailyRecordId(dailyRecord.getId()) + 1;

        LocalDateTime now = LocalDateTime.now();
        StudySession session = StudySession.builder()
                .dailyRecord(dailyRecord)
                .sessionSequence(periodNumber)
                .periodUnit(periodUnit)
                .isSelfStudy(request.isSelfStudy())
                .routineType(appliedRoutine)
                .studyMode(request.getStudyMode())
                .status(SessionStatus.IN_PROGRESS)
                .startedAt(now)
                .build();

        studySessionRepository.save(session);

        int inspectionCount = (appliedRoutine == RoutineType.REGULAR) ? 2 : 1;
        List<ScheduledInspectionInfo> scheduledInfos = createRandomInspections(session, durationSeconds, inspectionCount);

        return StartResponse.builder()
                .sessionId(session.getId())
                .periodNumber(periodNumber)
                .periodUnit(periodUnit)
                .isSelfStudy(session.isSelfStudy())
                .studyMode(session.getStudyMode())
                .durationSeconds(durationSeconds)
                .remainingToiletChances(dailyRecord.getRemainingToiletChances())
                .startedAt(now)
                .scheduledInspections(scheduledInfos)
                .build();
    }

    private List<ScheduledInspectionInfo> createRandomInspections(StudySession session, int durationSeconds, int count) {
        List<ScheduledInspectionInfo> list = new ArrayList<>();
        int minSec = 180;
        int maxSec = durationSeconds - 180;

        for (int i = 0; i < count; i++) {
            int randomSecond = ThreadLocalRandom.current().nextInt(minSec, maxSec + 1);
            InspectionLog log = InspectionLog.builder()
                    .studySession(session)
                    .inspectionType(InspectionType.RANDOM_CALL)
                    .scheduledSecond(randomSecond)
                    .result(InspectionResult.PENDING)
                    .build();
            inspectionLogRepository.save(log);

            list.add(ScheduledInspectionInfo.builder()
                    .inspectionId(log.getId())
                    .scheduledSecond(randomSecond)
                    .build());
        }
        list.sort(Comparator.comparingInt(ScheduledInspectionInfo::getScheduledSecond));
        return list;
    }

    @Transactional
    public ChangeModeResponse changeMode(Long sessionId, ChangeModeRequest request) {
        StudySession session = getSession(sessionId);
        session.changeStudyMode(request.getStudyMode());

        return ChangeModeResponse.builder()
                .sessionId(session.getId())
                .studyMode(session.getStudyMode())
                .build();
    }

    @Transactional
    public ToiletStartResponse startToilet(Long sessionId) {
        StudySession session = getSession(sessionId);
        DailyRecord dailyRecord = session.getDailyRecord();

        if (dailyRecord.getRemainingToiletChances() <= 0) {
            throw new IllegalStateException("또 가? 50분 공부해야 다시 쓸 수 있어.");
        }
        if (session.getToiletStartedAt() != null) {
            throw new IllegalStateException("이미 화장실 자리 비움 중입니다.");
        }

        LocalDateTime now = LocalDateTime.now();
        dailyRecord.useToiletChance();
        session.startToilet(now);

        return ToiletStartResponse.builder()
                .sessionId(session.getId())
                .toiletStartedAt(now)
                .maxAllowedSeconds(300)
                .remainingToiletChances(dailyRecord.getRemainingToiletChances())
                .build();
    }

    @Transactional
    public ToiletEndResponse endToilet(Long sessionId) {
        StudySession session = getSession(sessionId);
        if (session.getToiletStartedAt() == null) {
            throw new IllegalStateException("화장실 이용 중인 상태가 아닙니다.");
        }

        LocalDateTime now = LocalDateTime.now();
        int awaySeconds = (int) Duration.between(session.getToiletStartedAt(), now).getSeconds();
        int addedAwayMinutes = (int) Math.ceil(awaySeconds / 60.0);
        boolean isOvertime = awaySeconds > 300;

        DailyRecord dailyRecord = session.getDailyRecord();
        if (isOvertime) {
            dailyRecord.increaseWarningCount();

            // 적발 시 연속 기록 초기화
            session.updateHasWarning();
            dailyRecord.getUser().resetNoWarningPeriods();
        }

        session.endToilet(addedAwayMinutes);

        return ToiletEndResponse.builder()
                .sessionId(session.getId())
                .awaySeconds(awaySeconds)
                .awayMinutes(session.getAwayMinutes())
                .isOvertime(isOvertime)
                .warningCount(dailyRecord.getWarningCount())
                .build();
    }

    @Transactional
    public CompleteResponse completeSession(Long sessionId) {
        StudySession session = getSession(sessionId);
        if (session.getStatus() != SessionStatus.IN_PROGRESS) {
            throw new IllegalStateException("이미 종료된 교시입니다.");
        }

        // 일시 정지(Pause) 정책이므로 완주 시 기본 수업 시간(50분 or 25분) 전체 인정
        int recognizedFocusMinutes = (session.getRoutineType() == RoutineType.REGULAR) ? 50 : 25;

        LocalDateTime now = LocalDateTime.now();
        session.complete(recognizedFocusMinutes, now);

        DailyRecord dailyRecord = session.getDailyRecord();
        dailyRecord.addCompletedSession(session.getPeriodUnit(), recognizedFocusMinutes, session.getAwayMinutes());

        User user = dailyRecord.getUser();
        user.addTotalStudyMinutes(recognizedFocusMinutes);

        boolean isLunchTimeNext = !session.isSelfStudy()
                && !dailyRecord.isLunchCompleted()
                && dailyRecord.getCompletedPeriods() >= dailyRecord.getTargetPeriods();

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

        return CompleteResponse.builder()
                .sessionId(session.getId())
                .status(session.getStatus())
                .focusMinutes(recognizedFocusMinutes)
                .awayMinutes(session.getAwayMinutes())
                .completedPeriods(dailyRecord.getCompletedPeriods())
                .todayFocusMinutes(dailyRecord.getTodayFocusMinutes())
                .remainingToiletChances(dailyRecord.getRemainingToiletChances())
                .isLunchTimeNext(isLunchTimeNext)
                .endedAt(now)
                .build();
    }

    @Transactional
    public EarlyFinishResponse earlyFinishSelfStudy(Long sessionId, EarlyFinishRequest request) {
        StudySession session = getSession(sessionId);
        if (!session.isSelfStudy()) {
            throw new IllegalStateException("자율 교시만 중도 하교 정산이 가능합니다.");
        }
        if (session.getStatus() != SessionStatus.IN_PROGRESS) {
            throw new IllegalStateException("이미 종료된 교시입니다.");
        }

        int recognizedFocusMinutes = Math.max(0, request.getElapsedFocusMinutes());
        LocalDateTime now = LocalDateTime.now();

        session.complete(recognizedFocusMinutes, now);

        DailyRecord dailyRecord = session.getDailyRecord();
        // 자율 교시 중도 하교는 교시 수는 올리지 않고 순수 집중 분만 반영 후 하교(GO_HOME) 처리
        dailyRecord.addCompletedSession(0.0, recognizedFocusMinutes, session.getAwayMinutes());
        dailyRecord.getUser().addTotalStudyMinutes(recognizedFocusMinutes);
        dailyRecord.updateStatus(DailyStatus.GO_HOME);

        // 상장 조건 검사 및 지급
        userAwardService.checkAndGrantAwards(dailyRecord.getUser(), dailyRecord);

        return EarlyFinishResponse.builder()
                .sessionId(session.getId())
                .status(session.getStatus())
                .attendStatus(dailyRecord.getStatus())
                .focusMinutes(recognizedFocusMinutes)
                .todayFocusMinutes(dailyRecord.getTodayFocusMinutes())
                .endedAt(now)
                .build();
    }

    private StudySession getSession(Long sessionId) {
        return studySessionRepository.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 교시 세션입니다."));
    }
}
