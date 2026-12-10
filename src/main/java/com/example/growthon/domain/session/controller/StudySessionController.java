package com.example.growthon.domain.session.controller;

import com.example.growthon.domain.session.service.StudySessionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestBody;
import com.example.growthon.domain.session.dto.SessionDto.ChangeModeRequest;
import com.example.growthon.domain.session.dto.SessionDto.ChangeModeResponse;
import com.example.growthon.domain.session.dto.SessionDto.CompleteResponse;
import com.example.growthon.domain.session.dto.SessionDto.EarlyFinishRequest;
import com.example.growthon.domain.session.dto.SessionDto.EarlyFinishResponse;
import com.example.growthon.domain.session.dto.SessionDto.StartRequest;
import com.example.growthon.domain.session.dto.SessionDto.StartResponse;
import com.example.growthon.domain.session.dto.SessionDto.ToiletEndResponse;
import com.example.growthon.domain.session.dto.SessionDto.ToiletStartResponse;

@RestController
@RequestMapping("/api/sessions")
@RequiredArgsConstructor
public class StudySessionController {

    private final StudySessionService studySessionService;

    @PostMapping("/start")
    public ResponseEntity<StartResponse> startSession(@RequestBody StartRequest request) {
        return ResponseEntity.ok(studySessionService.startSession(request));
    }

    @PatchMapping("/{sessionId}/mode")
    public ResponseEntity<ChangeModeResponse> changeMode(
            @PathVariable Long sessionId,
            @RequestBody ChangeModeRequest request) {
        return ResponseEntity.ok(studySessionService.changeMode(sessionId, request));
    }

    @PostMapping("/{sessionId}/toilet/start")
    public ResponseEntity<ToiletStartResponse> startToilet(@PathVariable Long sessionId) {
        return ResponseEntity.ok(studySessionService.startToilet(sessionId));
    }

    @PostMapping("/{sessionId}/toilet/end")
    public ResponseEntity<ToiletEndResponse> endToilet(@PathVariable Long sessionId) {
        return ResponseEntity.ok(studySessionService.endToilet(sessionId));
    }

    @PostMapping("/{sessionId}/complete")
    public ResponseEntity<CompleteResponse> completeSession(@PathVariable Long sessionId) {
        return ResponseEntity.ok(studySessionService.completeSession(sessionId));
    }

    @PostMapping("/{sessionId}/early-finish")
    public ResponseEntity<EarlyFinishResponse> earlyFinishSelfStudy(
            @PathVariable Long sessionId,
            @RequestBody EarlyFinishRequest request) {
        return ResponseEntity.ok(studySessionService.earlyFinishSelfStudy(sessionId, request));
    }
}
