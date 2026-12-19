package com.growthon.domain.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

public class UserDto {

    // 회원가입 (입학원서 / 생기부 등록)
    @Getter
    @NoArgsConstructor
    @Schema(description = "회원가입 요청")
    public static class SignupRequest {

        @Schema(description = "아이디 (영문/숫자 4~30자)", example = "oakdongza")
        @NotBlank(message = "아이디를 입력해주세요.")
        @Pattern(regexp = "^[a-zA-Z0-9]{4,30}$", message = "아이디는 영문/숫자 4~30자로 적어주세요.")
        private String loginId;

        @Schema(description = "비밀번호 (4~20자)", example = "pass1234")
        @NotBlank(message = "비밀번호를 입력해주세요.")
        @Size(min = 4, max = 20, message = "비밀번호는 4~20자로 적어주세요.")
        private String password;

        @Schema(description = "이름 (1~8자)", example = "이승호")
        @NotBlank(message = "이름을 1~8자로 적어주세요.")
        @Size(min = 1, max = 8, message = "이름을 1~8자로 적어주세요.")
        private String name;
    }

    // 로그인 (등교하기)
    @Getter
    @NoArgsConstructor
    public static class LoginRequest {

        @NotBlank(message = "아이디를 입력해주세요.")
        private String loginId;

        @NotBlank(message = "비밀번호를 입력해주세요.")
        private String password;
    }

    // 토큰 재발급
    @Getter
    @NoArgsConstructor
    public static class ReissueRequest {

        @NotBlank(message = "refreshToken이 없습니다.")
        private String refreshToken;
    }

    @Getter
    @Builder
    @Schema(description = "회원가입 응답")
    public static class SignupResponse {
        @Schema(example = "1") private Long userId;
        @Schema(example = "oakdongza") private String loginId;
        @Schema(example = "이승호") private String name;
    }

    // 회원가입 / 로그인 / 재발급 공통 응답 (학생증 발급)
    @Getter
    @Builder
    @Schema(description = "토큰 응답 (학생증)")
    public static class TokenResponse {
        @Schema(example = "1")
        private Long userId;
        @Schema(example = "이승호")
        private String name;
        @Schema(description = "API 호출 시 Authorization 헤더에 사용")
        private String accessToken;
        @Schema(description = "accessToken 재발급용")
        private String refreshToken;
    }

    // 칠판 API
    @Getter
    @NoArgsConstructor
    public static class BlackboardRequest {
        @Size(max = 10, message = "목표는 10자 이내로 입력해주세요.")
        private String goalText;

        private LocalDate dDayDate;
    }

    @Getter
    @Builder
    public static class BlackboardResponse {
        private String goalText;
        private LocalDate dDayDate;
        private Long dDay;
    }

    // 불시점검 알림
    @Getter
    public static class NotificationRequest {
        @NotNull(message = "알림 허용 여부는 필수입니다.")
        private Boolean notificationAllowed;
    }

    @Getter
    @Builder
    public static class NotificationResponse {
        private boolean notificationAllowed;
    }
}
