package com.example.growthon.domain.user.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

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

    @Column(name = "goal_text", length = 100)
    private String goalText;

    @Column(name = "d_day_date")
    private LocalDate dDayDate;

    @Column(name = "equipped_title", length = 30)
    private String equippedTitle;

    public void addTotalStudyMinutes(int minutes) {
        this.totalStudyMinutes += minutes;
    }

    public void confiscateTitle() {
        this.equippedTitle = null;
    }
}
