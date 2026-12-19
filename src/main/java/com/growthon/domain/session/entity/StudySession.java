package com.growthon.domain.session.entity;

import com.growthon.domain.record.entity.DailyRecord;
import com.growthon.domain.record.enums.RoutineType;
import com.growthon.domain.session.enums.SessionStatus;
import com.growthon.domain.session.enums.StudyMode;
import jakarta.persistence.Table;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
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
    private int sessionSequence; // API 명세서의 periodNumber (교시 번호)로 반환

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
    private LocalDateTime toiletStartedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SessionStatus status;

    @Column(name = "started_at", nullable = false)
    private LocalDateTime startedAt;

    @Column(name = "ended_at")
    private LocalDateTime endedAt;

    @Builder.Default
    @Column(name = "has_warning", nullable = false)
    private boolean hasWarning = false; // 이번 교시 중 적발 여부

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

    public void complete(int recognizedFocusMinutes, LocalDateTime endedAt) {
        this.focusMinutes = recognizedFocusMinutes;
        this.status = SessionStatus.COMPLETED;
        this.endedAt = endedAt;
    }
    public boolean isOwnedBy(Long userId) {
        return this.dailyRecord.isOwnedBy(userId);
    }

    public boolean isInProgress() {
        return this.status == SessionStatus.IN_PROGRESS;
    }

    public boolean isOnToilet() {
        return this.toiletStartedAt != null;
    }

    // 적발 시 호출
    public void updateHasWarning() {
        this.hasWarning = true;
    }
}
