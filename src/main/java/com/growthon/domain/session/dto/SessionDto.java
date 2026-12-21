package com.growthon.domain.session.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.growthon.domain.record.enums.RoutineType;
import com.growthon.domain.session.enums.SessionStatus;
import com.growthon.domain.session.enums.StudyMode;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

public class SessionDto {

    // ===== 요청 =====

    @Getter
    @NoArgsConstructor
    @Schema(description = "교시 시작 요청")
    public static class StartRequest {

        @Schema(description = "일일 기록 ID (시간표 설정 응답의 dailyRecordId)", example = "1")
        @NotNull(message = "dailyRecordId를 입력해주세요.")
        private Long dailyRecordId;

        // Lombok getter가 isSelfStudy()라서 Json이 키를 "selfStudy"로 잡는 문제 → 키를 직접 연결
        @Schema(description = "자율 교시 여부 (목표 교시 + 점심시간 이후에만 true 가능)", example = "false")
        @JsonProperty("isSelfStudy")
        private boolean isSelfStudy;

        @Schema(description = "루틴. 비우면 시간표의 루틴 사용. 자율 교시의 '한 교시 더'는 REGULAR, '짧게 한 교시'는 SHORT",
                example = "REGULAR")
        private RoutineType routineType;

        @Schema(description = "공부 모드", example = "PC")
        @NotNull(message = "공부 모드(PC/BOOK)를 선택해주세요.")
        private StudyMode studyMode;
    }

    @Getter
    @NoArgsConstructor
    @Schema(description = "공부 모드 변경 요청")
    public static class ChangeModeRequest {

        @Schema(description = "공부 모드", example = "BOOK")
        @NotNull(message = "공부 모드(PC/BOOK)를 선택해주세요.")
        private StudyMode studyMode;
    }

    @Getter
    @NoArgsConstructor
    @Schema(description = "교시 그만하기 요청")
    public static class StopRequest {

        @Schema(description = "프론트 타이머 기준 실제 집중한 분 (일시정지 시간 제외)", example = "30")
        @Min(value = 0, message = "공부한 시간은 0분 이상이어야 합니다.")
        private int elapsedFocusMinutes;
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
        private int sessionSequence;        // 오늘 몇 번째 교시인지 (1, 2, 3 ...)
        private double periodNumber;        // 화면에 보여줄 교시 번호 (1.0, 1.5 ...) = 시간표의 nextPeriodNumber와 같은 기준
        private double periodUnit;
        private boolean isSelfStudy;
        private StudyMode studyMode;
        private int durationSeconds;
        private int remainingToiletChances;
        private LocalDateTime startedAt;
        private List<ScheduledInspectionInfo> scheduledInspections;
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
        private double targetPeriods;
        private int todayFocusMinutes;
        private int remainingToiletChances;
        private boolean isLunchTimeNext;
        private LocalDateTime endedAt;
        private int breakSeconds;   // 다음 쉬는 시간 길이 (시간표 루틴 기준)
    }

    // 그만하기 응답. 이후 프론트가 하교 API(POST /{dailyRecordId}/go_home)를 호출
    @Getter
    @Builder
    public static class StopResponse {
        private Long sessionId;
        private Long dailyRecordId;         // 바로 하교 API를 부를 수 있게 같이 내려줌
        private SessionStatus status;       // EARLY_LEAVE
        private int focusMinutes;
        private int todayFocusMinutes;
        private double completedPeriods;
        private LocalDateTime endedAt;
        private int breakSeconds;   // 다음 쉬는 시간 길이 (시간표 루틴 기준)
    }
}
