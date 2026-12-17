package com.growthon.domain.record.dto;

import com.growthon.domain.record.enums.DailyStatus;
import com.growthon.domain.record.enums.LunchType;
import com.growthon.domain.record.enums.RoutineType;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDate;
import java.util.List;

public class DailyRecordDTO {

    // 시간표 설정 DTO
    @Getter
    public static class TimetableRequest {
        private RoutineType routineType;
        private double targetPeriods;
        private boolean notificationAllowed;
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

    // 쉬는 시간 - 오늘 시간표 조회 DTO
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
