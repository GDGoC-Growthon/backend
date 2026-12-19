package com.growthon.domain.session.entity;

import com.growthon.domain.record.entity.DailyRecord;
import com.growthon.domain.record.enums.RoutineType;
import com.growthon.domain.session.enums.SessionStatus;
import com.growthon.domain.session.enums.StudyMode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "study_sessions")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
public class StudySession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "study_session_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "daily_record_id", nullable = false)
    private DailyRecord dailyRecord;

    @Column(name = "session_sequence", nullable = false)
    private int sessionSequence; // 오늘 몇 번째로 시작한 교시인지 (1, 2, 3 ...)

    @Column(name = "period_unit", nullable = false)
    private double periodUnit;

    @Builder.Default
    @Column(name = "is_self_study", nullable = false)
    private boolean isSelfStudy = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "routine_type", nullable = false, length = 20)
    private RoutineType routineType;

    @Enumerated(EnumType.STRING)
    @Column(name = "study_mode", nullable = false, length = 20)
    private StudyMode studyMode;

    @Builder.Default
    @Column(name = "focus_minutes", nullable = false)
    private int focusMinutes = 0;

    @Builder.Default
    @Column(name = "away_minutes", nullable = false)
    private int awayMinutes = 0;

    @Builder.Default
    @Column(name = "penalty_minutes", nullable = false)
    private int penaltyMinutes = 0;

    @Column(name = "toilet_started_at")
    private LocalDateTime toiletStartedAt;   // null이 아니면 "지금 화장실 중"

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SessionStatus status;

    @Column(name = "started_at", nullable = false)
    private LocalDateTime startedAt;

    @Column(name = "ended_at")
    private LocalDateTime endedAt;

    @Builder.Default
    @Column(name = "has_warning", nullable = false)
    private boolean hasWarning = false; // 이번 교시 중 적발 여부 (상장 연속 기록용)

    // ===== 상태 확인 =====

    // 이 교시의 주인인지 (교시 → 하루 기록 → 사용자)
    public boolean isOwnedBy(Long userId) {
        return this.dailyRecord.isOwnedBy(userId);
    }

    // 진행 중인 교시인지
    public boolean isInProgress() {
        return this.status == SessionStatus.IN_PROGRESS;
    }

    // 지금 화장실(자리 비움) 중인지
    public boolean isOnToilet() {
        return this.toiletStartedAt != null;
    }

    // ===== 상태 변경 =====

    public void changeStudyMode(StudyMode studyMode) {
        this.studyMode = studyMode;
    }

    public void startToilet(LocalDateTime now) {
        this.toiletStartedAt = now;
    }

    public void endToilet(int addedAwayMinutes) {
        this.awayMinutes += addedAwayMinutes;
        this.toiletStartedAt = null;
    }

    // 교시 완주
    public void complete(int recognizedFocusMinutes, LocalDateTime endedAt) {
        this.focusMinutes = recognizedFocusMinutes;
        this.status = SessionStatus.COMPLETED;
        this.endedAt = endedAt;
    }

    // 교시 도중 그만두기 (완주가 아니므로 EARLY_LEAVE로 구분)
    public void stop(int recognizedFocusMinutes, LocalDateTime endedAt) {
        this.focusMinutes = recognizedFocusMinutes;
        this.status = SessionStatus.EARLY_LEAVE;
        this.endedAt = endedAt;
    }

    // 적발 시 호출 (InspectionService.failInspection, 화장실 5분 초과)
    public void updateHasWarning() {
        this.hasWarning = true;
    }
}
