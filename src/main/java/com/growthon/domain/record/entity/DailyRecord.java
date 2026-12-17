package com.growthon.domain.record.entity;

import com.growthon.domain.record.enums.DailyStatus;
import com.growthon.domain.record.enums.LunchType;
import com.growthon.domain.record.enums.RoutineType;
import com.growthon.domain.user.entity.User;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

@Entity
@Table(name = "daily_records")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
public class DailyRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "daily_record_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "study_date", nullable = false)
    private LocalDate studyDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "routine_type", nullable = false, length = 20)
    private RoutineType routineType;

    @Builder.Default  // 기본값 설정을 위해 Builder 뒤에 ".Default" 붙이기
    @Column(name = "notification_allowed", nullable = false)
    private boolean notificationAllowed = false;

    @Column(name = "target_periods", nullable = false)
    private double targetPeriods;

    @Builder.Default
    @Column(name = "completed_periods", nullable = false)
    private double completedPeriods = 0.0;

    @Builder.Default
    @Column(name = "today_focus_minutes", nullable = false)
    private int todayFocusMinutes = 0;

    @Builder.Default
    @Column(name = "today_away_minutes", nullable = false)
    private int todayAwayMinutes = 0;

    @Builder.Default
    @Column(name = "warning_count", nullable = false)
    private int warningCount = 0;

    @Builder.Default
    @Column(name = "remaining_toilet_chances", nullable = false)
    private int remainingToiletChances = 1;

    @Builder.Default
    @Column(name = "minutes_since_last_toilet", nullable = false)
    private int minutesSinceLastToilet = 0;

    @Column(name = "target_award_code", length = 30)
    private String targetAwardCode;

    @Builder.Default
    @Column(name = "lunch_completed", nullable = false)
    private boolean lunchCompleted = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "lunch_type", length = 20)
    private LunchType lunchType;

    @Builder.Default
    @Column(name = "sleep_penalty_applied", nullable = false)
    private boolean sleepPenaltyApplied = false;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DailyStatus status;

    public void addCompletedSession(double periodUnit, int focusMinutes, int awayMinutes) {
        this.completedPeriods += periodUnit;
        this.todayFocusMinutes += focusMinutes;
        this.todayAwayMinutes += awayMinutes;

        if (this.remainingToiletChances == 0) {
            this.minutesSinceLastToilet += focusMinutes;
            if (this.minutesSinceLastToilet >= 50) {
                this.remainingToiletChances = 1;
                this.minutesSinceLastToilet = 0;
            }
        }
    }

    public void useToiletChance() {
        this.remainingToiletChances = 0;
        this.minutesSinceLastToilet = 0;
    }

    public void increaseWarningCount() {
        this.warningCount += 1;
    }

    public void updateStatus(DailyStatus status) {
        this.status = status;
    }

    // DailyRecord
    public boolean isOwnedBy(Long userId) {
        return this.user.getId().equals(userId);
    }

    public void updateTimetable(RoutineType routineType, boolean notificationAllowed, double targetPeriods) {
        this.routineType = routineType;
        this.notificationAllowed = notificationAllowed;
        this.targetPeriods = this.completedPeriods + targetPeriods;
        this.status = DailyStatus.ATTENDING;
    }

    public double getNextPeriodNumber() {
        double unit = (this.routineType == RoutineType.REGULAR) ? 1.0 : 0.5;
        return this.completedPeriods + unit;
    }

    public void completeLunch(LunchType lunchType) {
        this.lunchType = lunchType;
        this.lunchCompleted = true;
    }

    public void applySleepPenalty() {
        this.lunchType = LunchType.SLEEP;
        this.sleepPenaltyApplied = true;
        this.status = DailyStatus.FORCED_LEAVE;
    }
}
