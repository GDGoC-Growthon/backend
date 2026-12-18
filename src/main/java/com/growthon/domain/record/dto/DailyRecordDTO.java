package com.growthon.domain.record.dto;

import com.growthon.domain.record.enums.DailyStatus;
import com.growthon.domain.record.enums.LunchType;
import com.growthon.domain.record.enums.RoutineType;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDate;
import java.util.List;

public class DailyRecordDTO {
    // 등교
    @Getter
    @Builder
    public static class HomeResponse {
        private boolean hasRecord;
        private Long dailyRecordId;
        private String userName;
        private LocalDate studyDate;
        private RoutineType routineType;
        private boolean notificationAllowed;
        private double targetPeriods;
        private double completedPeriods;
        private double nextPeriodNumber;
        private int todayFocusMinutes;
        private int totalStudyMinutes;
        private DailyStatus dailyStatus;
    }

    // 시간표 설정
    @Getter
    public static class TimetableRequest {
        @NotNull(message = "루틴 타입은 필수입니다.")
        private RoutineType routineType;

        @NotNull(message = "알림 허용 여부는 필수입니다.")
        private Boolean notificationAllowed;
    }

    @Getter
    @Builder
    public static class TimetableResponse {
        private Long dailyRecordId;
        private LocalDate studyDate;
        private RoutineType routineType;
        private boolean notificationAllowed;
        private double targetPeriods;
        private double completedPeriods;
        private double nextPeriodNumber; // 다음 교시
        private DailyStatus dailyStatus;
    }

    // 불시점검 알림
    @Getter
    public static class NotificationRequest {
        @NotNull(message = "알림 허용 여부는 필수입니다.")
        private Boolean notificationAllowed;
    }

    @Getter
    @Builder
    public static class NotificationResponse {
        private Long dailyRecordId;
        private boolean notificationAllowed;
    }

    // 쉬는 시간 - 오늘 시간표 조회
    @Getter
    @Builder
    public static class BreakTimetableResponse {
        private Long dailyRecordId;
        private RoutineType routineType;
        private double targetPeriods;
        private double completedPeriods;
        private double nextPeriodNumber;
        private int todayFocusMinutes; // 오늘 공부 시간
        private int totalStudyMinutes; // 누적 총 공부 시간
        private DailyStatus dailyStatus;
    }

    // 점심시간
    @Getter
    public static class LunchCompleteRequest {
        @NotNull(message = "점심 유형은 필수입니다.")
        private LunchType lunchType;
    }

    @Getter
    @Builder
    public static class LunchCompleteResponse {
        private Long dailyRecordId;
        private int warningCount;
        private boolean lunchCompleted;
        private LunchType lunchType;
        private boolean sleepPenaltyApplied;
        private DailyStatus dailyStatus;
    }

    // 하교
    @Getter
    @Builder
    public static class AwardInfo {
        private String awardCode;
    }

    @Getter
    @Builder
    public static class GoHomeResponse {
        private Long dailyRecordId;
        private String userName;
        private LocalDate studyDate;
        private int todayFocusMinutes;
        private double completedPeriods;
        private DailyStatus dailyStatus;
        private List<AwardInfo> awards;
    }
}
