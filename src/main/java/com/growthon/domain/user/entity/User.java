package com.growthon.domain.user.entity;

import com.growthon.domain.award.enums.AwardCode;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

@Entity
@Table(name = "users")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "user_id")
    private Long id;

    @Column(name = "login_id", nullable = false, unique = true, length = 30)
    private String loginId;

    @Column(nullable = false, length = 8)
    private String name;

    @Column(nullable = false, length = 100)
    private String password;

    @Builder.Default
    @Column(name = "total_study_minutes", nullable = false)
    private int totalStudyMinutes = 0;

    @Column(name = "goal_text", length = 10)
    private String goalText;

    @Column(name = "d_day_date")
    private LocalDate dDayDate;

    @Column(name = "equipped_title", length = 30)
    private String equippedTitle;

    @Builder.Default
    @Column(name = "no_warning_periods", nullable = false)
    private int noWarningPeriods = 0; // 적발 없이 유지한 교시 수

    @Builder.Default
    @Column(name = "attendance_days", nullable = false)
    private int attendanceDays = 0; // 연속 출석일

    @Column(name = "last_attendance_date")
    private LocalDate lastAttendanceDate; // 마지막 출석일

    @Enumerated(EnumType.STRING)
    @Column(name = "pinned_award_code", length = 30)
    private AwardCode pinnedAwardCode; // 도전과제 고정

    @Builder.Default  // 기본값 설정을 위해 Builder 뒤에 ".Default" 붙이기
    @Column(name = "notification_allowed", nullable = false)
    private boolean notificationAllowed = false;

    public void addTotalStudyMinutes(int minutes) {
        this.totalStudyMinutes += minutes;
    }

    public void updateEquippedTitle(String equippedTitle) {
        this.equippedTitle = equippedTitle;
    }

    // 적발 없이 교시 완료 시 +1
    public void increaseNoWarningPeriods() {
        this.noWarningPeriods += 1;
    }

    // 적발 될 시 0으로 초기화
    public void resetNoWarningPeriods() {
        this.noWarningPeriods = 0;
    }

    // 연속 출석일을 더해주는 메소드
    public void updateAttendance(LocalDate today) {
        if (today.equals(this.lastAttendanceDate)) {
            return;
        }

        if (today.minusDays(1).equals(this.lastAttendanceDate)) {
            this.attendanceDays += 1; // 어제 출석했으면 연속 출석 +1
        } else {
            this.attendanceDays = 1;
        }
        this.lastAttendanceDate = today;
    }

    public void updateBlackboard(String goalText, LocalDate dDayDate) {
        if (goalText != null) {
            this.goalText = goalText;
        }
        if (dDayDate != null) {
            this.dDayDate = dDayDate;
        }
    }

    // 디데이 계산
    public Long calculateDDay() {
        if (this.dDayDate == null) {
            return null;
        }

        return ChronoUnit.DAYS.between(LocalDate.now(), this.dDayDate);
    }

    // 불시점검 알림 허용 변경
    public void updateNotificationAllowed(boolean notificationAllowed) {
        this.notificationAllowed = notificationAllowed;
    }

    public void updatePinnedAwardCode(AwardCode pinnedAwardCode) {
        this.pinnedAwardCode = pinnedAwardCode;
    }
}
