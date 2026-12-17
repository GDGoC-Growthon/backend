package com.growthon.domain.record.service;

import com.growthon.domain.record.dto.DailyRecordDTO.*;
import com.growthon.domain.record.entity.DailyRecord;
import com.growthon.domain.record.enums.DailyStatus;
import com.growthon.domain.record.enums.LunchType;
import com.growthon.domain.record.repository.DailyRecordRepository;
import com.growthon.domain.session.repository.StudySessionRepository;
import com.growthon.domain.user.entity.User;
import com.growthon.domain.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;


@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DailyRecordService {

    private final UserRepository userRepository;
    private final DailyRecordRepository dailyRecordRepository;
    private final StudySessionRepository studySessionRepository;

    // 시간표 설정
    @Transactional
    public TimetableResponse createTimetable(Long userId, TimetableRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 학생입니다."));

        LocalDate studyDate = LocalDate.now();

        // 오늘 기준 기록이 이미 있다면 이어서
        Optional<DailyRecord> existingRecord = dailyRecordRepository.findByUserAndStudyDate(user, studyDate);

        DailyRecord dailyRecord;
        if (existingRecord.isPresent()) {
            dailyRecord = existingRecord.get();
            dailyRecord.updateTimetable(
                    request.getRoutineType(),
                    request.isNotificationAllowed(),
                    request.getTargetPeriods()
            );
        } else {
            dailyRecord = dailyRecordRepository.save(
                    DailyRecord.builder()
                            .user(user)
                            .studyDate(studyDate)
                            .routineType(request.getRoutineType())
                            .notificationAllowed(request.isNotificationAllowed())
                            .targetPeriods(request.getTargetPeriods())
                            .status(DailyStatus.ATTENDING)
                            .build()
            );
        }

        double nextPeriodNumber = dailyRecord.getNextPeriodNumber();

        return TimetableResponse.builder()
                .dailyRecordId(dailyRecord.getId())
                .studyDate(dailyRecord.getStudyDate())
                .routineType(dailyRecord.getRoutineType())
                .notificationAllowed(dailyRecord.isNotificationAllowed())
                .targetPeriods(dailyRecord.getTargetPeriods())
                .completedPeriods(dailyRecord.getCompletedPeriods())
                .nextPeriodNumber(nextPeriodNumber)
                .dailyStatus(dailyRecord.getStatus())
                .build();
    }

    // 쉬는 시간 - 오늘 시간표 조회
    public BreakTimetableResponse getTimetable(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 학생입니다."));

        DailyRecord dailyRecord = dailyRecordRepository.findByUserAndStudyDate(user, LocalDate.now())
                .orElseThrow(() -> new IllegalArgumentException("오늘 등교한 기록이 없습니다."));

        double nextPeriodNumber = dailyRecord.getNextPeriodNumber();

        return BreakTimetableResponse.builder()
                .dailyRecordId(dailyRecord.getId())
                .routineType(dailyRecord.getRoutineType())
                .targetPeriods(dailyRecord.getTargetPeriods())
                .completedPeriods(dailyRecord.getCompletedPeriods())
                .nextPeriodNumber(nextPeriodNumber)
                .todayFocusMinutes(dailyRecord.getTodayFocusMinutes())
                .totalStudyMinutes(dailyRecord.getUser().getTotalStudyMinutes())
                .dailyStatus(dailyRecord.getStatus())
                .build();
    }

    // 점심시간 - 정상 완료
    @Transactional
    public LunchCompleteResponse completeLunch(Long userId, Long dailyRecordId, LunchCompleteRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 학생입니다."));

        DailyRecord dailyRecord = dailyRecordRepository.findByUserAndId(user, dailyRecordId)
                .orElseThrow(() -> new IllegalArgumentException("오늘 등교한 기록이 없습니다."));

        LunchType lunchType = request.getLunchType();

        if (dailyRecord.isLunchCompleted() || dailyRecord.getStatus() != DailyStatus.ATTENDING) {
            throw new IllegalArgumentException("지금은 점심시간이 아니에요.");
        }

        dailyRecord.completeLunch(lunchType);

        return LunchCompleteResponse.builder()
                .dailyRecordId(dailyRecordId)
                .warningCount(dailyRecord.getWarningCount())
                .lunchCompleted(dailyRecord.isLunchCompleted())
                .lunchType(dailyRecord.getLunchType())
                .sleepPenaltyApplied(dailyRecord.isSleepPenaltyApplied())
                .dailyStatus(dailyRecord.getStatus())
                .build();
    }

    // 점심시간 - 응답 없음
    @Transactional
    public LunchCompleteResponse timeoutLunchSleep(Long userId, Long dailyRecordId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 학생입니다."));

        DailyRecord dailyRecord = dailyRecordRepository.findByUserAndId(user, dailyRecordId)
                .orElseThrow(() -> new IllegalArgumentException("오늘 등교한 기록이 없습니다."));

        if (dailyRecord.isLunchCompleted() || dailyRecord.getStatus() != DailyStatus.ATTENDING) {
            throw new IllegalArgumentException("지금은 점심시간이 아니에요.");
        }

        dailyRecord.applySleepPenalty();

        return LunchCompleteResponse.builder()
                .dailyRecordId(dailyRecordId)
                .warningCount(dailyRecord.getWarningCount())
                .lunchCompleted(dailyRecord.isLunchCompleted())
                .lunchType(dailyRecord.getLunchType())
                .sleepPenaltyApplied(dailyRecord.isSleepPenaltyApplied())
                .dailyStatus(dailyRecord.getStatus())
                .build();
    }

    // 하교
    @Transactional
    public GoHomeResponse goHome(Long userId, Long dailyRecordId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 학생입니다."));

        DailyRecord dailyRecord = dailyRecordRepository.findByUserAndId(user, dailyRecordId)
                .orElseThrow(() -> new IllegalArgumentException("오늘 등교한 기록이 없습니다."));

        DailyStatus dailyStatus = dailyRecord.getStatus();

        if (dailyStatus == DailyStatus.EARLY_LEAVE || dailyStatus == DailyStatus.GO_HOME) {
            throw new IllegalArgumentException("이미 하교한 상태입니다.");
        }

        if (dailyStatus == DailyStatus.ATTENDING) {
            if (dailyRecord.getCompletedPeriods() >= dailyRecord.getTargetPeriods()) {
                dailyRecord.updateStatus(DailyStatus.GO_HOME);
            } else {
                dailyRecord.updateStatus(DailyStatus.EARLY_LEAVE);
            }
        }

        // 오늘 받은 상장 조회
        List<AwardInfo> awards = List.of(); // Award 기능 구현 전이라 임시 빈 리스트

        return GoHomeResponse.builder()
                .dailyRecordId(dailyRecord.getId())
                .userName(user.getName())
                .studyDate(dailyRecord.getStudyDate())
                .todayFocusMinutes(dailyRecord.getTodayFocusMinutes())
                .completedPeriods(dailyRecord.getCompletedPeriods())
                .dailyStatus(dailyRecord.getStatus())
                .awards(awards)
                .build();
    }
}
