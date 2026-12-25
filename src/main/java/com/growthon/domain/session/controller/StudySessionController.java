package com.growthon.domain.session.controller;

import com.growthon.domain.session.dto.SessionDto.ChangeModeRequest;
import com.growthon.domain.session.dto.SessionDto.ChangeModeResponse;
import com.growthon.domain.session.dto.SessionDto.CompleteResponse;
import com.growthon.domain.session.dto.SessionDto.StartRequest;
import com.growthon.domain.session.dto.SessionDto.StartResponse;
import com.growthon.domain.session.dto.SessionDto.StopRequest;
import com.growthon.domain.session.dto.SessionDto.StopResponse;
import com.growthon.domain.session.dto.SessionDto.ToiletEndResponse;
import com.growthon.domain.session.dto.SessionDto.ToiletStartResponse;
import com.growthon.domain.session.service.StudySessionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "2. 수업 (교시)", description = "교시 시작/종료/그만하기, 공부 모드, 화장실")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class StudySessionController {

    private final StudySessionService studySessionService;

    @Operation(summary = "교시 시작",
            description = "일반 교시는 목표 교시 전까지, 자율 교시(isSelfStudy=true)는 목표 달성 + 점심시간 이후에만 가능. "
                    + "정규 50분(점검 2회), 단축 25분(점검 1회)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "교시 시작 성공"),
            @ApiResponse(responseCode = "400", description = "하교한 상태 / 진행 중인 교시 있음 / 목표 이미 달성 / 자율 교시 불가 / 입력값 오류"),
            @ApiResponse(responseCode = "403", description = "본인의 일일 기록이 아님"),
            @ApiResponse(responseCode = "404", description = "존재하지 않는 일일 기록")
    })
    @PostMapping("/start")
    public ResponseEntity<StartResponse> startSession(
            @Parameter(hidden = true) @AuthenticationPrincipal Long userId,
            @Valid @RequestBody StartRequest request) {
        return ResponseEntity.ok(studySessionService.startSession(userId, request));
    }

    @Operation(summary = "공부 모드 변경", description = "PC ↔ BOOK 전환. 진행 중인 교시에서만 가능")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "변경 성공"),
            @ApiResponse(responseCode = "400", description = "이미 종료된 교시"),
            @ApiResponse(responseCode = "403", description = "본인의 교시가 아님")
    })
    @PatchMapping("/{sessionId}/mode")
    public ResponseEntity<ChangeModeResponse> changeMode(
            @Parameter(hidden = true) @AuthenticationPrincipal Long userId,
            @Parameter(description = "교시 세션 ID", example = "1") @PathVariable Long sessionId,
            @Valid @RequestBody ChangeModeRequest request) {
        return ResponseEntity.ok(studySessionService.changeMode(userId, sessionId, request));
    }

    @Operation(summary = "화장실 / 자리 비움 시작",
            description = "50분 공부마다 1회 충전 (최대 1회). 최대 300초 허용. 자리 비움 동안 교시 타이머는 일시정지")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "자리 비움 시작"),
            @ApiResponse(responseCode = "400", description = "이미 자리 비움 중 / 남은 횟수 없음 / 이미 종료된 교시"),
            @ApiResponse(responseCode = "403", description = "본인의 교시가 아님")
    })
    @PostMapping("/{sessionId}/toilet/start")
    public ResponseEntity<ToiletStartResponse> startToilet(
            @Parameter(hidden = true) @AuthenticationPrincipal Long userId,
            @Parameter(description = "교시 세션 ID", example = "1") @PathVariable Long sessionId) {
        return ResponseEntity.ok(studySessionService.startToilet(userId, sessionId));
    }

    @Operation(summary = "화장실 / 자리 비움 복귀", description = "300초를 넘기면 경고 1회 추가")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "복귀 완료"),
            @ApiResponse(responseCode = "400", description = "자리 비움 중이 아님"),
            @ApiResponse(responseCode = "403", description = "본인의 교시가 아님")
    })
    @PostMapping("/{sessionId}/toilet/end")
    public ResponseEntity<ToiletEndResponse> endToilet(
            @Parameter(hidden = true) @AuthenticationPrincipal Long userId,
            @Parameter(description = "교시 세션 ID", example = "1") @PathVariable Long sessionId) {
        return ResponseEntity.ok(studySessionService.endToilet(userId, sessionId));
    }

    @Operation(summary = "교시 종료 (완주)",
            description = "정규 50분 / 단축 25분 전체 인정. 목표 달성 + 점심 전이면 lunchTimeNext = true. 자리 비움 중에는 불가")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "교시 종료"),
            @ApiResponse(responseCode = "400", description = "이미 종료된 교시 / 자리 비움 중"),
            @ApiResponse(responseCode = "403", description = "본인의 교시가 아님")
    })
    @PostMapping("/{sessionId}/complete")
    public ResponseEntity<CompleteResponse> completeSession(
            @Parameter(hidden = true) @AuthenticationPrincipal Long userId,
            @Parameter(description = "교시 세션 ID", example = "1") @PathVariable Long sessionId) {
        return ResponseEntity.ok(studySessionService.completeSession(userId, sessionId));
    }

    @Operation(summary = "교시 그만하기 (일반 / 자율 공통)",
            description = "교시를 중간에 끝내고 집중한 분만 인정(서버 시간 기준으로 최대값 제한). "
                    + "출석 상태와 상장은 이어서 하교 API(POST /{dailyRecordId}/go_home)에서 처리")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "그만하기 처리 완료"),
            @ApiResponse(responseCode = "400", description = "이미 종료된 교시 / 자리 비움 중"),
            @ApiResponse(responseCode = "403", description = "본인의 교시가 아님")
    })
    @PostMapping("/{sessionId}/stop")
    public ResponseEntity<StopResponse> stopSession(
            @Parameter(hidden = true) @AuthenticationPrincipal Long userId,
            @Parameter(description = "교시 세션 ID", example = "1") @PathVariable Long sessionId,
            @Valid @RequestBody StopRequest request) {
        return ResponseEntity.ok(studySessionService.stopSession(userId, sessionId, request));
    }
}
