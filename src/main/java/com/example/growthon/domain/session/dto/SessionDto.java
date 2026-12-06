package com.example.growthon.domain.session.dto;

import com.example.growthon.domain.record.enums.DailyStatus;
import com.example.growthon.domain.record.enums.RoutineType;
import com.example.growthon.domain.session.enums.StudyMode;
import com.example.growthon.domain.session.enums.SessionStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

public class SessionDto {

    @Getter
    public static class StartRequest {
        private Long dailyRecordId;
        private boolean isSelfStudy;
        private RoutineType routineType;
        private StudyMode studyMode;
    }

    @Getter
    @Builder
    public static class ScheduledInspectionInfo {
        private Long inspectionId;
        private int scheduledSecond;
    }

    @Getter
    @Builder
    public static class StartResponse {
        private Long sessionId;
        private int periodNumber;
        private double periodUnit;
        private boolean isSelfStudy;
        private StudyMode studyMode;
        private int durationSeconds;
        private int remainingToiletChances;
        private LocalDateTime startedAt;
        private List<ScheduledInspectionInfo> scheduledInspections;
    }

    @Getter
    public static class ChangeModeRequest {
        private StudyMode                     studyMode; // PC or BOOK
    }

    @Getter
    @Builder
    public static class ChangeModeResponse {
        private Long sessionId;
        private StudyMode studyMode;
    }

    @Getter
    @Builder
    public static class ToiletStartResponse {
        private Long sessionId;
        private LocalDateTime toiletStartedAt;
        private int maxAllowedSeconds;
        private int remainingToiletChances;
    }

    @Getter
    @Builder
    public static class ToiletEndResponse {
        private Long sessionId;
        private int awaySeconds;
        private int awayMinutes;
        private boolean isOvertime;
        private int warningCount;
    }

    @Getter
    @Builder
    public static class CompleteResponse {
        private Long sessionId;
        private SessionStatus status;
        private int focusMinutes;
        private int awayMinutes;
        private double completedPeriods;
        private int todayFocusMinutes;
        private int remainingToiletChances;
        private boolean isLunchTimeNext;
        private LocalDateTime endedAt;
    }

    // 자율 교시 중 "하교하기" 클릭 시 중도 하교 정산
    @Getter
    public static class EarlyFinishRequest {
        private int elapsedFocusMinutes; // 프론트 타이머가 실제로 집중한 분 (일시정지 시간 제외)
    }

    @Getter
    @Builder
    public static class EarlyFinishResponse {
        private Long sessionId;
        private SessionStatus status;
        private DailyStatus attendStatus;
        private int focusMinutes;
        private int todayFocusMinutes;
        private LocalDateTime endedAt;
    }
}
