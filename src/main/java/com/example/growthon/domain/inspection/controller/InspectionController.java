package com.example.growthon.domain.inspection.controller;

import com.example.growthon.domain.inspection.service.InspectionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestBody;
import com.example.growthon.domain.inspection.dto.InspectionDto.FailRequest;
import com.example.growthon.domain.inspection.dto.InspectionDto.FailResponse;
import com.example.growthon.domain.inspection.dto.InspectionDto.PassResponse;
import com.example.growthon.domain.inspection.dto.InspectionDto.PenaltyCompleteResponse;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class InspectionController {

    private final InspectionService inspectionService;

    @PostMapping("/inspections/{inspectionId}/pass")
    public ResponseEntity<PassResponse> passInspection(@PathVariable Long inspectionId) {
        return ResponseEntity.ok(inspectionService.passInspection(inspectionId));
    }

    @PostMapping("/sessions/{sessionId}/inspections/fail")
    public ResponseEntity<FailResponse> failInspection(
            @PathVariable Long sessionId,
            @RequestBody FailRequest request) {
        return ResponseEntity.ok(inspectionService.failInspection(sessionId, request));
    }

    @PostMapping("/inspections/{inspectionId}/penalty-complete")
    public ResponseEntity<PenaltyCompleteResponse> completePenalty(@PathVariable Long inspectionId) {
        return ResponseEntity.ok(inspectionService.completePenalty(inspectionId));
    }
}
