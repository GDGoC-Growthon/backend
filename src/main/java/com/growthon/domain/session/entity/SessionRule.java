package com.growthon.domain.session.entity;

import com.growthon.domain.record.enums.RoutineType;

// 루틴별 교시 규칙을 한 곳에 모아 둠
// RoutineType은 건드리지 않고, 수업 쪽에서만 쓰는 규칙으로 따로 둠
public record SessionRule(
        double periodUnit,      // 완료 시 올라가는 교시 수
        int durationSeconds,    // 교시 타이머
        int focusMinutes,       // 완주 시 인정되는 공부 분
        int inspectionCount,     // 교시당 불시점검 횟수
        int breakSeconds        // 쉬는 시간(시간표 루틴 기준으로)
) {
    private static final SessionRule REGULAR_RULE = new SessionRule(1.0, 3000, 50, 2, 600);
    private static final SessionRule SHORT_RULE = new SessionRule(0.5, 1500, 25, 1, 300);

    public static SessionRule of(RoutineType routineType) {
        return switch (routineType) {
            case REGULAR -> REGULAR_RULE;
            case SHORT -> SHORT_RULE;
        };
    }
}
