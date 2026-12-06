package com.example.growthon.domain.inspection.entity;

import com.example.growthon.domain.inspection.enums.InspectionResult;
import com.example.growthon.domain.inspection.enums.InspectionType;
import com.example.growthon.domain.inspection.enums.PenaltyType;
import com.example.growthon.domain.session.entity.StudySession;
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

@Entity
@Table(name = "inspection_log")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
public class InspectionLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "inspection_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "study_session_id", nullable = false)
    private StudySession studySession;

    @Enumerated(EnumType.STRING)
    @Column(name = "inspection_type", nullable = false, length = 20)
    private InspectionType inspectionType;

    @Column(name = "scheduled_second")
    private Integer scheduledSecond;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private InspectionResult result;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "penalty_type", nullable = false, length = 20)
    private PenaltyType penaltyType = PenaltyType.None;

    @Builder.Default
    @Column(name = "penalty_completed", nullable = false)
    private boolean penaltyCompleted = false;

    public void pass() {
        this.result = InspectionResult.PASSED;
    }

    public void fail(PenaltyType penaltyType) {
        this.result = InspectionResult.FAILED;
        this.penaltyType = penaltyType;
    }

    public void completePenalty() {
        this.penaltyCompleted = true;
    }
}
