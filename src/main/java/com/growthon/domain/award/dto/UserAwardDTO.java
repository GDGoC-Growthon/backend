package com.growthon.domain.award.dto;

import com.growthon.domain.award.enums.AwardCode;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Getter;

import java.util.List;

public class UserAwardDTO {

    // 상장 타이틀
    @Getter
    public static class EquipTitleRequest {
        @NotNull(message = "상장 코드는 필수입니다.")
        private AwardCode awardCode;
    }

    @Getter
    @Builder
    public static class EquippedTitleResponse {
        private AwardCode awardCode;
        private String equippedTitle;
    }

    // 이달의 공부왕 - 전체 목록
    @Getter
    @Builder
    public static class MonthlyRankingBoardResponse {
        private boolean notificationAllowed;
        private int month;
        private List<MonthlyRank> rankings;
        private MonthlyRank myRank;
    }

    // 랭킹 한 줄
    @Getter
    @Builder
    public static class MonthlyRank {
        private Long userId;
        private Integer rank;
        private String name;
        private String equippedTitle;
        private int monthlyStudyMinutes;

        public void updateRank(Integer rank) {
            this.rank = rank;
        }
    }

    // 상장 전체 목록 조회
    @Getter
    @Builder
    public static class AwardBoardListResponse {
        private boolean notificationAllowed;
        private List<AwardBoardResponse> awards;
        private PinnedAwardResponse pinnedAward;
    }

    @Getter
    @Builder
    public static class AwardBoardResponse {
        private AwardCode awardCode;
        private String challenge;
        private String condition;
        private String title;
        private boolean isEarned;
        private boolean isEquipped;
    }

    // 하교 시 오늘 획득한 상장 정보
    @Getter
    @Builder
    public static class TodayEarnedAwardResponse {
        private AwardCode awardCode;
        private String challenge;
        private String condition;
        private String title;
    }

    // 도전과제 고정
    @Getter
    public static class PinAwardRequest {
        @NotNull(message = "상장 코드는 필수입니다.")
        private AwardCode awardCode;
    }

    @Getter
    @Builder
    public static class PinnedAwardResponse {
        private AwardCode pinnedAwardCode;
        private String challenge;
        private String condition;
        private String title;
        private Integer currentValue;
        private Double targetValue;
    }
}
