package com.growthon.domain.award.controller;

import com.growthon.domain.award.dto.UserAwardDTO.*;
import com.growthon.domain.award.service.UserAwardService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class UserAwardController {

    private final UserAwardService userAwardService;

    // 상장 타이틀 수정
    @PatchMapping("/award/equip")
    public ResponseEntity<EquippedTitleResponse> updateUserAward(@AuthenticationPrincipal Long userId,
                                                                 @Valid @RequestBody EquipTitleRequest request) {
        return ResponseEntity.ok(userAwardService.updateEquipTitle(userId, request));
    }

    // 게시판(도전과제/상장) 목록 조회
    @GetMapping("/award")
    public ResponseEntity<AwardBoardListResponse> getAwardBoard(@AuthenticationPrincipal Long userId) {
        return ResponseEntity.ok(userAwardService.getAwardBoard(userId));
    }

    // 이달의 공부왕 랭킹 조회
    @GetMapping("/ranking")
    public ResponseEntity<MonthlyRankingBoardResponse> getRanking(@AuthenticationPrincipal Long userId) {
        return ResponseEntity.ok(userAwardService.getMonthlyStudyRanking(userId));
    }

    // 학업우수상 테스트용 (삭제 예정)
    @PostMapping("/award/test/academic-excellence")
    public ResponseEntity<Void> triggerAcademicExcellence() {
        userAwardService.grantAcademicExcellence();
        return ResponseEntity.ok().build();
    }
}
