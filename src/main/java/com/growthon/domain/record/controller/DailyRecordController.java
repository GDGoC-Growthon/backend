package com.growthon.domain.record.controller;

import com.growthon.domain.record.dto.DailyRecordDTO.*;
import com.growthon.domain.record.service.DailyRecordService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "4. 등교 / 시간표 / 점심 / 하교", description = "등교, 시간표 설정/조회, 점심시간, 하교")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class DailyRecordController {

    private final DailyRecordService dailyRecordService;

    @Operation(summary = "등교하기", description = "당일 공부 기록 조회 또는 신규 생성 후 현재 상태 복원")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "조회 성공"),
            @ApiResponse(responseCode = "404", description = "존재하지 않는 사용자")
    })
    @GetMapping("/home")
    public ResponseEntity<HomeResponse> getHome(@Parameter(hidden = true) @AuthenticationPrincipal Long userId) {
        return ResponseEntity.ok(dailyRecordService.getHome(userId));
    }

    @Operation(summary = "시간표 설정", description = "루틴 REGULAR(50분)/SHORT(25분) 중 선택")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "시간표 설정 성공"),
            @ApiResponse(responseCode = "400", description = "입력값 오류"),
            @ApiResponse(responseCode = "404", description = "존재하지 않는 사용자")
    })
    @PostMapping("/timetable")
    public ResponseEntity<TimetableResponse> createTimetable(@Parameter(hidden = true) @AuthenticationPrincipal Long userId,
                                                             @Valid @RequestBody TimetableRequest request) {
        return ResponseEntity.ok(dailyRecordService.createTimetable(userId, request));
    }

    @Operation(summary = "오늘의 시간표 및 진행 상태 조회", description = "쉬는 시간에 오늘 시간표와 누적 공부 시간/교시 진행 상태 조회")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "시간표 조회 성공"),
            @ApiResponse(responseCode = "404", description = "존재하지 않는 사용자 또는 당일 기록")
    })
    @GetMapping("/timetable/today")
    public ResponseEntity<BreakTimetableResponse> getTimetable(@Parameter(hidden = true) @AuthenticationPrincipal Long userId) {
        return ResponseEntity.ok(dailyRecordService.getTimetable(userId));
    }

    @Operation(summary = "점심시간 완료", description = "밥 먹으러 가기 / 낮잠 / 자율학습 선택")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "점심시간 완료 처리 성공"),
            @ApiResponse(responseCode = "400", description = "점심시간 진행 가능 상태가 아님 또는 입력값 오류"),
            @ApiResponse(responseCode = "403", description = "본인의 일일 기록이 아님"),
            @ApiResponse(responseCode = "404", description = "존재하지 않는 일일 기록")
    })
    @PostMapping("/{dailyRecordId}/lunch/complete")
    public ResponseEntity<LunchCompleteResponse> completeLunch(@Parameter(hidden = true) @AuthenticationPrincipal Long userId,
                                                               @Parameter(description = "일일 기록 ID", example = "1") @PathVariable Long dailyRecordId,
                                                               @Valid @RequestBody LunchCompleteRequest lunchCompleteRequest) {
        return ResponseEntity.ok(dailyRecordService.completeLunch(userId, dailyRecordId, lunchCompleteRequest));
    }

    @Operation(summary = "낮잠 미응답 처리", description = "낮잠 후 기상 확인 미응답 시 하교 처리")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "낮잠 미응답 처리 완료"),
            @ApiResponse(responseCode = "400", description = "점심시간 진행 가능 상태가 아님"),
            @ApiResponse(responseCode = "403", description = "본인의 일일 기록이 아님"),
            @ApiResponse(responseCode = "404", description = "존재하지 않는 일일 기록")
    })
    @PostMapping("/{dailyRecordId}/lunch/sleep_timeout")
    public ResponseEntity<LunchCompleteResponse> timeoutLunchSleep(@Parameter(hidden = true) @AuthenticationPrincipal Long userId,
                                                                   @Parameter(description = "일일 기록 ID", example = "1") @PathVariable Long dailyRecordId) {
        return ResponseEntity.ok(dailyRecordService.timeoutLunchSleep(userId, dailyRecordId));
    }

    @Operation(summary = "하교", description = "목표 교시 달성 여부에 따라 하교(GO_HOME) 또는 조퇴(EARLY_LEAVE) 확정 및 오늘 획득한 상장 반환")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "하교 정산 완료"),
            @ApiResponse(responseCode = "400", description = "진행 중인 교시 있음 / 이미 하교 또는 조퇴한 상태"),
            @ApiResponse(responseCode = "403", description = "본인의 일일 기록이 아님"),
            @ApiResponse(responseCode = "404", description = "존재하지 않는 사용자 또는 일일 기록")
    })
    @PostMapping("/{dailyRecordId}/go_home")
    public ResponseEntity<GoHomeResponse> goHome(@Parameter(hidden = true) @AuthenticationPrincipal Long userId,
                                                 @Parameter(description = "일일 기록 ID", example = "1") @PathVariable Long dailyRecordId) {
        return ResponseEntity.ok(dailyRecordService.goHome(userId, dailyRecordId));
    }
}
