package com.example.growthon.domain.inspection.dto;

import com.example.growthon.domain.inspection.enums.InspectionResult;
import com.example.growthon.domain.inspection.enums.InspectionType;
import com.example.growthon.domain.inspection.enums.PenaltyType;
import lombok.Builder;
import lombok.Getter;

import java.util.List;

public class InspectionDto {

    @Getter
    @Builder
    public static class PassResponse {
        private Long inspectionId;
        private InspectionResult result;
    }

    @Getter
    public static class FailRequest {
        private Long inspectionId;                // TAP_LEAVE -> 실시간 적발 시 null
        private InspectionType inspectionType;    // RANDOM_CALL or TAB_LEAVE
    }

    @Getter
    @Builder
    public static class FailResponse {
        private Long inspectionId;
        private InspectionType inspectionType;
        private InspectionResult result;
        private int warningCount;
        private PenaltyType penaltyType;
        private List<String> copySentences;      // 2회차 이상 적발 시 깜지 문장 3개
    }

    @Getter
    @Builder
    public static class PenaltyCompleteResponse {
        private Long inspectionId;
        private boolean penaltyCompleted;        // 벌칙 수행완료 유무 확인
    }
}
