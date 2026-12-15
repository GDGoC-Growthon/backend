package com.growthon.domain.session.controller;

import com.growthon.domain.session.service.StudySessionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestBody;
import com.growthon.domain.session.dto.SessionDto.ChangeModeRequest;
import com.growthon.domain.session.dto.SessionDto.ChangeModeResponse;
import com.growthon.domain.session.dto.SessionDto.CompleteResponse;
import com.growthon.domain.session.dto.SessionDto.EarlyFinishRequest;
import com.growthon.domain.session.dto.SessionDto.EarlyFinishResponse;
import com.growthon.domain.session.dto.SessionDto.StartRequest;
import com.growthon.domain.session.dto.SessionDto.StartResponse;
import com.growthon.domain.session.dto.SessionDto.ToiletEndResponse;
import com.growthon.domain.session.dto.SessionDto.ToiletStartResponse;

@Tag(name = "2. 수업 (교시)", description = "교시 시작/종료, 공부 모드, 화장실, 자율 교시 중도 하교")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class StudySessionController {

    private final StudySessionService studySessionService;

    @Operation(summary = "교시 시작",
            description = "교시를 시작하고 불시점검 예약 시간을 발급합니다. 정규 50분(점검 2회), 단축 25분(점검 1회)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "교시 시작 성공"),
            @ApiResponse(responseCode = "400", description = "존재하지 않는 일일 기록")
    })
    @PostMapping("/start")
    public ResponseEntity<StartResponse> startSession(@RequestBody StartRequest request) {
        return ResponseEntity.ok(studySessionService.startSession(request));
    }

    @Operation(summary = "공부 모드 변경", description = "PC ↔ BOOK 전환")
    @PatchMapping("/{sessionId}/mode")
    public ResponseEntity<ChangeModeResponse> changeMode(
            @PathVariable Long sessionId,
            @RequestBody ChangeModeRequest request) {
        return ResponseEntity.ok(studySessionService.changeMode(sessionId, request));
    }

    @Operation(summary = "화장실(자리비움) 시작", description = "50분 공부 시 화장실(자리비움) 1회 충전(최대 1회). 이용 가능 시간 : 최대 300초까지 허용")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "자리 비움 시작"),
            @ApiResponse(responseCode = "400", description = "남은 횟수 없음(또 가?) 또는 이미 자리 비움 중")
    })
    @PostMapping("/{sessionId}/toilet/start")
    public ResponseEntity<ToiletStartResponse> startToilet(@PathVariable Long sessionId) {
        return ResponseEntity.ok(studySessionService.startToilet(sessionId));
    }

    @Operation(summary = "화장실 / 자리 비움 복귀", description = "300초를 넘기면 경고 1회 추가")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "복귀 완료"),
            @ApiResponse(responseCode = "400", description = "자리 비움 중이 아님")
    })
    @PostMapping("/{sessionId}/toilet/end")
    public ResponseEntity<ToiletEndResponse> endToilet(@PathVariable Long sessionId) {
        return ResponseEntity.ok(studySessionService.endToilet(sessionId));
    }

    @Operation(summary = "교시 종료",
            description = "완주 시 정규 50분 / 단축 25분 전체 인정. 목표 교시를 채우면 lunchTimeNext = true")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "교시 종료"),
            @ApiResponse(responseCode = "400", description = "이미 종료된 교시")
    })
    @PostMapping("/{sessionId}/complete")
    public ResponseEntity<CompleteResponse> completeSession(@PathVariable Long sessionId) {
        return ResponseEntity.ok(studySessionService.completeSession(sessionId));
    }

    @Operation(summary = "자율 교시 중도 하교",
            description = "자율 교시에서만 가능. 실제 집중한 시간만 인정하고 출석 상태를 'GO_HOME'으로 변경")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "하교 처리 완료"),
            @ApiResponse(responseCode = "400", description = "자율 교시가 아님 또는 이미 종료된 교시")
    })
    @PostMapping("/{sessionId}/early-finish")
    public ResponseEntity<EarlyFinishResponse> earlyFinishSelfStudy(
            @PathVariable Long sessionId,
            @RequestBody EarlyFinishRequest request) {
        return ResponseEntity.ok(studySessionService.earlyFinishSelfStudy(sessionId, request));
    }
}
