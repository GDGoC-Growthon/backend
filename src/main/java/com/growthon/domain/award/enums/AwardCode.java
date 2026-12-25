package com.growthon.domain.award.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum AwardCode {
    // 도전과제 코드("도전과제 이름", "달성 조건", "타이틀 이름", "달성 수치")

    EFFORT("노력상", "첫 교시 완료", "시작이 반이다", 0.5),
    PERFECT_ATTENDANCE("개근상", "20일 연속 정규 교시 완료", "결석이 뭐예요?", 20.0),
    EXEMPLARY("모범상", "적발 없이 교시 10번 연속 마치기", "모범생", 10.0),
    DILIGENCE_10H("성실상", "누적 공부 시간 10시간 달성", "공부 워밍업", 10.0),
    DILIGENCE_30H("성실상", "누적 공부 시간 30시간 달성", "집중력 만렙", 30.0),
    DILIGENCE_50H("성실상", "누적 공부 시간 50시간 달성", "의자에 본드칠한", 50.0),
    IMPROVEMENT("향상상", "지난주보다 이번 주 공부 시간 증가", "폭풍 성장 중", 1.0),
    ACADEMIC_EXCELLENCE("학업우수상", "이달의 공부왕 월간 1위 달성", "이달의 전교 1등", 1.0);

    private final String challenge;
    private final String condition;
    private final String title;
    private final double targetValue;
}
