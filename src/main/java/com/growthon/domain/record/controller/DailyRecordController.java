package com.growthon.domain.record.controller;

import com.growthon.domain.record.dto.DailyRecordDTO.*;
import com.growthon.domain.record.service.DailyRecordService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class DailyRecordController {

    private final DailyRecordService dailyRecordService;

    // 등교하기 및 당일 기록 복원
    @GetMapping("/home")
    public ResponseEntity<HomeResponse> getHome(@AuthenticationPrincipal Long userId) {
        return ResponseEntity.ok(dailyRecordService.getHome(userId));
    }

    // 시간표 설정
    @PostMapping("/timetable")
    public ResponseEntity<TimetableResponse> createTimetable(@AuthenticationPrincipal Long userId,
                                                             @Valid @RequestBody TimetableRequest request) {
        return ResponseEntity.ok(dailyRecordService.createTimetable(userId, request));
    }

    // 쉬는 시간 - 오늘 시간표 조회
    @GetMapping("/timetable/today")
    public ResponseEntity<BreakTimetableResponse> getTimetable(@AuthenticationPrincipal Long userId) {
        return ResponseEntity.ok(dailyRecordService.getTimetable(userId));
    }

    // 불시점검 알림 설정 변경
    @PatchMapping("/{dailyRecordId}/notification")
    public ResponseEntity<NotificationResponse> updateNotification(@AuthenticationPrincipal Long userId,
                                                                   @PathVariable Long dailyRecordId,
                                                                   @Valid @RequestBody NotificationRequest request) {
        return ResponseEntity.ok(dailyRecordService.updateNotification(userId, dailyRecordId, request));
    }

    // 점심시간 - 정상 완료
    @PostMapping("/{dailyRecordId}/lunch/complete")
    public ResponseEntity<LunchCompleteResponse> completeLunch(@AuthenticationPrincipal Long userId,
                                                               @PathVariable Long dailyRecordId,
                                                               @Valid @RequestBody LunchCompleteRequest lunchCompleteRequest) {
        return ResponseEntity.ok(dailyRecordService.completeLunch(userId, dailyRecordId, lunchCompleteRequest));
    }

    // 점심시간 - 반응 없음
    @PostMapping("/{dailyRecordId}/lunch/sleep_timeout")
    public ResponseEntity<LunchCompleteResponse> timeoutLunchSleep(@AuthenticationPrincipal Long userId,
                                                                   @PathVariable Long dailyRecordId) {
        return ResponseEntity.ok(dailyRecordService.timeoutLunchSleep(userId, dailyRecordId));
    }

    // 하교
    @PostMapping("/{dailyRecordId}/go_home")
    public ResponseEntity<GoHomeResponse> goHome(@AuthenticationPrincipal Long userId,
                                                 @PathVariable Long dailyRecordId) {
        return ResponseEntity.ok(dailyRecordService.goHome(userId, dailyRecordId));
    }
}
