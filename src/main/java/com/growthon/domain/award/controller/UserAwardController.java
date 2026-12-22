package com.growthon.domain.award.controller;

import com.growthon.domain.award.dto.UserAwardDTO.*;
import com.growthon.domain.award.service.UserAwardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "5. 게시판 (이달의 공부왕 / 도전과제)", description = "이달의 공부왕 랭킹, 도전과제 목록, 타이틀 장착/해제, 도전과제 고정/해제")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class UserAwardController {

    private final UserAwardService userAwardService;

    @Operation(summary = "장착한 타이틀 수정", description = "보유한 상장의 타이틀을 대표 타이틀로 장착 (불시점검 알림 허용 필수)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "타이틀 장착 성공"),
            @ApiResponse(responseCode = "400", description = "보유하지 않은 상장 또는 입력값 오류"),
            @ApiResponse(responseCode = "403", description = "불시점검 알림 비허용 상태"),
            @ApiResponse(responseCode = "404", description = "존재하지 않는 사용자")
    })
    @PatchMapping("/award/equip")
    public ResponseEntity<EquippedTitleResponse> updateUserAward(@Parameter(hidden = true) @AuthenticationPrincipal Long userId,
                                                                 @Valid @RequestBody EquipTitleRequest request) {
        return ResponseEntity.ok(userAwardService.updateEquipTitle(userId, request));
    }

    @Operation(summary = "장착한 타이틀 해제", description = "현재 장착 중인 대표 타이틀 해제")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "타이틀 해제 성공"),
            @ApiResponse(responseCode = "404", description = "존재하지 않는 사용자")
    })
    @DeleteMapping("/award/equip")
    public ResponseEntity<EquippedTitleResponse> deleteUserAward(@Parameter(hidden = true) @AuthenticationPrincipal Long userId) {
        return ResponseEntity.ok(userAwardService.deleteEquippedTitle(userId));
    }

    @Operation(summary = "도전과제 목록 조회", description = "전체 도전과제 목록, 보유/장착 여부 조회")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "도전과제 목록 조회 성공"),
            @ApiResponse(responseCode = "404", description = "존재하지 않는 사용자")
    })
    @GetMapping("/award")
    public ResponseEntity<AwardBoardListResponse> getAwardBoard(@Parameter(hidden = true) @AuthenticationPrincipal Long userId) {
        return ResponseEntity.ok(userAwardService.getAwardBoard(userId));
    }

    @Operation(summary = "이달의 공부왕 랭킹 조회", description = "이번 달 누적 공부 시간 기준 전체 랭킹 및 내 순위 조회")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "랭킹 조회 성공"),
            @ApiResponse(responseCode = "404", description = "존재하지 않는 사용자")
    })
    @GetMapping("/ranking")
    public ResponseEntity<MonthlyRankingBoardResponse> getRanking(@Parameter(hidden = true) @AuthenticationPrincipal Long userId) {
        return ResponseEntity.ok(userAwardService.getMonthlyStudyRanking(userId));
    }

    @Operation(summary = "[테스트용] 학업우수상 수동 지급", description = "지난달 1위 학업우수상 지급 테스트 (삭제 예정)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "학업우수상 지급 성공"),
            @ApiResponse(responseCode = "404", description = "지난달 랭킹 데이터 또는 사용자 없음")
    })
    @PostMapping("/award/test/academic-excellence")
    public ResponseEntity<Void> triggerAcademicExcellence() {
        userAwardService.grantAcademicExcellence();
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "상단에 도전과제 고정", description = "미달성 도전과제 중 1개를 상단에 고정 (불시점검 알림 허용 필수)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "도전과제 고정 성공"),
            @ApiResponse(responseCode = "400", description = "이미 획득한 상장 또는 입력값 오류"),
            @ApiResponse(responseCode = "403", description = "불시점검 알림 비허용 상태"),
            @ApiResponse(responseCode = "404", description = "존재하지 않는 사용자")
    })
    @PatchMapping("/award/pin")
    public ResponseEntity<PinnedAwardResponse> updatePinAward(@Parameter(hidden = true) @AuthenticationPrincipal Long userId,
                                                              @Valid @RequestBody PinAwardRequest request
    ) {
        return ResponseEntity.ok(userAwardService.updatePinAward(userId, request));
    }

    @Operation(summary = "상단에 도전과제 해제", description = "상단에 고정된 도전과제 해제")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "도전과제 고정 해제 성공"),
            @ApiResponse(responseCode = "404", description = "존재하지 않는 사용자")
    })
    @DeleteMapping("/award/pin")
    public ResponseEntity<PinnedAwardResponse> deletePinAward(@Parameter(hidden = true) @AuthenticationPrincipal Long userId) {
        return ResponseEntity.ok(userAwardService.deletePinAward(userId));
    }
}
