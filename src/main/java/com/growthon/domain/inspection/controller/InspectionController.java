package com.growthon.domain.inspection.controller;

import com.growthon.domain.inspection.dto.InspectionDto.FailRequest;
import com.growthon.domain.inspection.dto.InspectionDto.FailResponse;
import com.growthon.domain.inspection.dto.InspectionDto.PassResponse;
import com.growthon.domain.inspection.dto.InspectionDto.PenaltyCompleteResponse;
import com.growthon.domain.inspection.service.InspectionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "3. 불시점검", description = "호명 통과, 적발(경고/깜지), 깜지 벌칙 완료")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class InspectionController {

    private final InspectionService inspectionService;

    @Operation(summary = "불시점검 통과", description = "호명에 제때 응답했을 때 호출")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "통과 처리"),
            @ApiResponse(responseCode = "403", description = "본인의 점검 기록이 아님"),
            @ApiResponse(responseCode = "404", description = "존재하지 않는 불시점검 기록")
    })
    @PostMapping("/{inspectionId}/pass")
    public ResponseEntity<PassResponse> passInspection(
            @Parameter(hidden = true) @AuthenticationPrincipal Long userId,
            @Parameter(description = "불시점검 ID (교시 시작 응답의 scheduledInspections)", example = "1")
            @PathVariable Long inspectionId) {
        return ResponseEntity.ok(inspectionService.passInspection(userId, inspectionId));
    }

    @Operation(summary = "불시점검 적발",
            description = "하루 첫 적발은 경고(WARNING), 2회째부터는 깜지(COPY_TEXT) 문장 3개 반환. "
                    + "호명 미응답은 inspectionId 포함, 탭 이탈(TAB_LEAVE) 실시간 적발은 inspectionId null")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "적발 처리 + 벌칙 종류 반환"),
            @ApiResponse(responseCode = "400", description = "해당 교시의 불시점검이 아님"),
            @ApiResponse(responseCode = "403", description = "본인의 교시가 아님"),
            @ApiResponse(responseCode = "404", description = "존재하지 않는 교시 또는 불시점검 기록")
    })
    @PostMapping("/{sessionId}/inspections/fail")
    public ResponseEntity<FailResponse> failInspection(
            @Parameter(hidden = true) @AuthenticationPrincipal Long userId,
            @Parameter(description = "교시 세션 ID", example = "1") @PathVariable Long sessionId,
            @RequestBody FailRequest request) {
        return ResponseEntity.ok(inspectionService.failInspection(userId, sessionId, request));
    }

    @Operation(summary = "깜지 벌칙 완료", description = "깜지를 다 쓰고 호출하면 penaltyCompleted = true")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "벌칙 완료 처리"),
            @ApiResponse(responseCode = "403", description = "본인의 점검 기록이 아님"),
            @ApiResponse(responseCode = "404", description = "존재하지 않는 불시점검 기록")
    })
    @PostMapping("/{inspectionId}/penalty-complete")
    public ResponseEntity<PenaltyCompleteResponse> completePenalty(
            @Parameter(hidden = true) @AuthenticationPrincipal Long userId,
            @Parameter(description = "불시점검 ID", example = "1") @PathVariable Long inspectionId) {
        return ResponseEntity.ok(inspectionService.completePenalty(userId, inspectionId));
    }
}
