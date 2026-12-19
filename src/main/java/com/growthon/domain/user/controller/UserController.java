package com.growthon.domain.user.controller;

import com.growthon.domain.user.dto.UserDto.NotificationRequest;
import com.growthon.domain.user.dto.UserDto.NotificationResponse;
import com.growthon.domain.user.dto.UserDto.BlackboardRequest;
import com.growthon.domain.user.dto.UserDto.BlackboardResponse;
import com.growthon.domain.user.dto.UserDto.LoginRequest;
import com.growthon.domain.user.dto.UserDto.ReissueRequest;
import com.growthon.domain.user.dto.UserDto.SignupRequest;
import com.growthon.domain.user.dto.UserDto.TokenResponse;
import com.growthon.domain.user.dto.UserDto.SignupResponse;
import com.growthon.domain.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "1. 회원가입 / 로그인", description = "입학원서 제출, 등교하기, 토큰 재발급")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @Operation(summary = "회원가입", description = "가입 후 다시 로그인 창으로 돌아갑니다.")
    @SecurityRequirements   // 이 API는 토큰 필요 없음 (자물쇠 표시 제거)
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "가입 성공!"),
            @ApiResponse(responseCode = "400", description = "입력값 오류 (예: 이름 1~8자)"),
            @ApiResponse(responseCode = "409", description = "이미 사용 중인 아이디")
    })
    // 회원가입 → 201 Created
    @PostMapping("/auth/signup")
    public ResponseEntity<SignupResponse> signup(@Valid @RequestBody SignupRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.signup(request));
    }

    @Operation(summary = "로그인 (등교하기)")
    @SecurityRequirements
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "로그인 성공 + 토큰 발급"),
            @ApiResponse(responseCode = "401", description = "아이디 또는 비밀번호가 틀림")
    })

    // 로그인 → 200 OK
    @PostMapping("/auth/login")
    public ResponseEntity<TokenResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(userService.login(request));
    }

    @Operation(summary = "토큰 재발급", description = "앱을 다시 열었을 때나 accessToken이 만료됐을 때 사용합니다.")
    @SecurityRequirements
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "재발급 성공"),
            @ApiResponse(responseCode = "401", description = "만료되었거나 잘못된 refreshToken")
    })

    // 토큰 재발급 → 200 OK
    @PostMapping("/auth/token")
    public ResponseEntity<TokenResponse> reissue(@Valid @RequestBody ReissueRequest request) {
        return ResponseEntity.ok(userService.reissue(request));
    }

    // 칠판 API - 조회
    @GetMapping("/blackboard")
    public ResponseEntity<BlackboardResponse> getBlackboard(@AuthenticationPrincipal Long userId) {
        return ResponseEntity.ok(userService.getBlackboard(userId));
    }

    // 칠판 API - 수정
    @PatchMapping("/blackboard")
    public ResponseEntity<BlackboardResponse> updateBlackboard(@AuthenticationPrincipal Long userId,
                                                               @Valid @RequestBody BlackboardRequest request) {
        return ResponseEntity.ok(userService.updateBlackboard(userId, request));
    }

    // 불시점검 알림 설정 변경
    @PatchMapping("/notification")
    public ResponseEntity<NotificationResponse> updateNotification(@AuthenticationPrincipal Long userId,
                                                                   @Valid @RequestBody NotificationRequest request) {
        return ResponseEntity.ok(userService.updateNotification(userId, request));
    }
}
