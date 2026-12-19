package com.growthon.domain.record.service;

import com.growthon.domain.award.dto.UserAwardDTO.TodayEarnedAwardResponse;
import com.growthon.domain.award.service.UserAwardService;
import com.growthon.domain.record.dto.DailyRecordDTO.*;
import com.growthon.domain.record.entity.DailyRecord;
import com.growthon.domain.record.enums.DailyStatus;
import com.growthon.domain.record.repository.DailyRecordRepository;
import com.growthon.domain.user.entity.User;
import com.growthon.domain.user.repository.UserRepository;
import com.growthon.global.exception.BadRequestException;
import com.growthon.global.exception.ErrorCode;
import com.growthon.global.exception.ForbiddenException;
import com.growthon.global.exception.NotFoundException;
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
    private final UserAwardService userAwardService;

    // 등교
    public HomeResponse getHome(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException(ErrorCode.USER_NOT_FOUND));

        Optional<DailyRecord> existingRecord = dailyRecordRepository.findByUserAndStudyDate(user, LocalDate.now());

        // 오늘 첫 등교인 경우
        if (existingRecord.isEmpty()) {
            return HomeResponse.builder()
                    .hasRecord(false)
                    .userName(user.getName())
                    .studyDate(LocalDate.now())
                    .totalStudyMinutes(user.getTotalStudyMinutes())
                    .build();
        }

        // 오늘 등교 기록이 있는 경우
        DailyRecord dailyRecord = existingRecord.get();

        return HomeResponse.builder()
                .hasRecord(true)
                .dailyRecordId(dailyRecord.getId())
                .userName(user.getName())
                .studyDate(dailyRecord.getStudyDate())
                .routineType(dailyRecord.getRoutineType())
                .notificationAllowed(dailyRecord.isNotificationAllowed())
                .targetPeriods(dailyRecord.getTargetPeriods())
                .completedPeriods(dailyRecord.getCompletedPeriods())
                .nextPeriodNumber(dailyRecord.getNextPeriodNumber())
                .todayFocusMinutes(dailyRecord.getTodayFocusMinutes())
                .totalStudyMinutes(user.getTotalStudyMinutes())
                .dailyStatus(dailyRecord.getStatus())
                .build();
    }

    // 시간표 설정
    @Transactional
    public TimetableResponse createTimetable(Long userId, TimetableRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException(ErrorCode.USER_NOT_FOUND));

        LocalDate studyDate = LocalDate.now();

        // 오늘 기준 기록이 이미 있다면 이어서
        Optional<DailyRecord> existingRecord = dailyRecordRepository.findByUserAndStudyDate(user, studyDate);

        DailyRecord dailyRecord;
        if (existingRecord.isPresent()) {
            dailyRecord = existingRecord.get();
            dailyRecord.updateTimetable(
                    request.getRoutineType(),
                    request.getNotificationAllowed()
            );
        } else {
            dailyRecord = dailyRecordRepository.save(
                    DailyRecord.builder()
                            .user(user)
                            .studyDate(studyDate)
                            .routineType(request.getRoutineType())
                            .notificationAllowed(request.getNotificationAllowed())
                            .targetPeriods(2.0)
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

    // 불시점검 알림 설정 변경
    @Transactional
    public NotificationResponse updateNotification(Long userId, Long dailyRecordId, NotificationRequest request) {
        DailyRecord dailyRecord = dailyRecordRepository.findById(dailyRecordId)
                .orElseThrow(() -> new NotFoundException(ErrorCode.DAILY_RECORD_NOT_FOUND));

        if (!dailyRecord.isOwnedBy(userId)) {
            throw new ForbiddenException(ErrorCode.NOT_MY_RECORD);
        }

        dailyRecord.updateNotificationAllowed(request.getNotificationAllowed());

        return NotificationResponse.builder()
                .dailyRecordId(dailyRecord.getId())
                .notificationAllowed(dailyRecord.isNotificationAllowed())
                .build();
    }

    // 쉬는 시간 - 오늘 시간표 조회
    public BreakTimetableResponse getTimetable(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException(ErrorCode.USER_NOT_FOUND));

        DailyRecord dailyRecord = dailyRecordRepository.findByUserAndStudyDate(user, LocalDate.now())
                .orElseThrow(() -> new NotFoundException(ErrorCode.DAILY_RECORD_NOT_FOUND));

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
        DailyRecord dailyRecord = dailyRecordRepository.findById(dailyRecordId)
                .orElseThrow(() -> new NotFoundException(ErrorCode.DAILY_RECORD_NOT_FOUND));

        if (!dailyRecord.isOwnedBy(userId)) {
            throw new ForbiddenException(ErrorCode.NOT_MY_RECORD);
        }

        if (dailyRecord.isLunchCompleted() || dailyRecord.getStatus() != DailyStatus.ATTENDING) {
            throw new BadRequestException(ErrorCode.NOT_LUNCH_TIME);
        }

        dailyRecord.completeLunch(request.getLunchType());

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
        DailyRecord dailyRecord = dailyRecordRepository.findById(dailyRecordId)
                .orElseThrow(() -> new NotFoundException(ErrorCode.DAILY_RECORD_NOT_FOUND));

        if (!dailyRecord.isOwnedBy(userId)) {
            throw new ForbiddenException(ErrorCode.NOT_MY_RECORD);
        }

        if (dailyRecord.isLunchCompleted() || dailyRecord.getStatus() != DailyStatus.ATTENDING) {
            throw new BadRequestException(ErrorCode.NOT_LUNCH_TIME);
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
                .orElseThrow(() -> new NotFoundException(ErrorCode.USER_NOT_FOUND));

        DailyRecord dailyRecord = dailyRecordRepository.findById(dailyRecordId)
                .orElseThrow(() -> new NotFoundException(ErrorCode.DAILY_RECORD_NOT_FOUND));

        if (!dailyRecord.isOwnedBy(userId)) {
            throw new ForbiddenException(ErrorCode.NOT_MY_RECORD);
        }

        DailyStatus dailyStatus = dailyRecord.getStatus();

        if (dailyStatus == DailyStatus.EARLY_LEAVE || dailyStatus == DailyStatus.GO_HOME) {
            throw new BadRequestException(ErrorCode.ALREADY_GO_HOME);
        }

        if (dailyStatus == DailyStatus.ATTENDING) {
            if (dailyRecord.getCompletedPeriods() >= dailyRecord.getTargetPeriods()) {
                dailyRecord.updateStatus(DailyStatus.GO_HOME);
            } else {
                dailyRecord.updateStatus(DailyStatus.EARLY_LEAVE);
            }
        }

        // 오늘 받은 상장 조회
        List<TodayEarnedAwardResponse> todayAwards = userAwardService.getTodayEarnedAwards(user);

        return GoHomeResponse.builder()
                .dailyRecordId(dailyRecord.getId())
                .userName(dailyRecord.getUser().getName())
                .studyDate(dailyRecord.getStudyDate())
                .todayFocusMinutes(dailyRecord.getTodayFocusMinutes())
                .completedPeriods(dailyRecord.getCompletedPeriods())
                .dailyStatus(dailyRecord.getStatus())
                .awards(todayAwards)
                .build();
    }
}
