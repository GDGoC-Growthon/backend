package com.growthon.global.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {
    // Common
    INTERNAL_SERVER_ERROR("COMMON_001", HttpStatus.INTERNAL_SERVER_ERROR, "서버 내부 오류가 발생했습니다."),
    INVALID_INPUT_VALUE("COMMON_002", HttpStatus.BAD_REQUEST, "입력값이 올바르지 않습니다."),
    INVALID_REQUEST_BODY("COMMON_003", HttpStatus.BAD_REQUEST, "요청 본문의 형식이 올바르지 않습니다."),
    RESOURCE_NOT_FOUND("COMMON_004", HttpStatus.NOT_FOUND, "요청한 경로를 찾을 수 없습니다."),
    METHOD_NOT_ALLOWED("COMMON_005", HttpStatus.METHOD_NOT_ALLOWED, "지원하지 않는 요청 방식입니다."),
    UNSUPPORTED_MEDIA_TYPE("COMMON_006", HttpStatus.UNSUPPORTED_MEDIA_TYPE, "지원하지 않는 요청 형식입니다."),
    INVALID_STATE("COMMON_007", HttpStatus.BAD_REQUEST, "지금은 처리할 수 없는 요청입니다."),

    // User
    USER_NOT_FOUND("USER_001", HttpStatus.NOT_FOUND, "사용자를 찾을 수 없습니다."),
    DUPLICATE_LOGIN_ID("USER_002", HttpStatus.CONFLICT, "이미 사용 중인 아이디입니다."),

    // Auth
    AUTH_REQUIRED("AUTH_001", HttpStatus.UNAUTHORIZED, "로그인이 필요합니다."),
    INVALID_CREDENTIALS("AUTH_002", HttpStatus.UNAUTHORIZED, "아이디 또는 비밀번호가 틀렸습니다."),
    TOKEN_NOT_USING("AUTH_003", HttpStatus.UNAUTHORIZED, "토큰을 입력하세요."),
    INVALID_TOKEN_TYPE("AUTH_004", HttpStatus.UNAUTHORIZED, "잘못된 토큰 타입입니다."),
    INVALID_REFRESH_TOKEN("AUTH_005", HttpStatus.UNAUTHORIZED, "유효하지 않은 Refresh Token입니다."),
    REFRESH_TOKEN_NOT_FOUND("AUTH_006", HttpStatus.UNAUTHORIZED, "로그인 기록이 없습니다."),
    REFRESH_TOKEN_REUSED("AUTH_007", HttpStatus.UNAUTHORIZED, "이미 사용한 Refresh Token입니다."),
    ACCESS_PERMISSION_REQUIRED("AUTH_008", HttpStatus.FORBIDDEN, "관리자의 권한이 필요합니다."),

    // Study
    DAILY_RECORD_NOT_FOUND("STUDY_001", HttpStatus.NOT_FOUND, "존재하지 않는 일일 기록입니다."),
    SESSION_NOT_FOUND("STUDY_002", HttpStatus.NOT_FOUND, "존재하지 않는 교시입니다."),
    INSPECTION_NOT_FOUND("STUDY_003", HttpStatus.NOT_FOUND, "존재하지 않는 불시점검 기록입니다."),
    NOT_MY_RECORD("STUDY_004", HttpStatus.FORBIDDEN, "본인의 기록만 사용할 수 있습니다."),
    INSPECTION_SESSION_MISMATCH("STUDY_005", HttpStatus.BAD_REQUEST, "해당 교시의 불시점검이 아닙니다."),
    NOT_LUNCH_TIME("STUDY_006", HttpStatus.BAD_REQUEST, "이미 점심시간을 완료했거나 점심시간이 아닙니다."),
    ALREADY_GO_HOME("STUDY_007", HttpStatus.BAD_REQUEST, "이미 하교한 상태입니다."),

    // Session (교시)
    SESSION_ALREADY_ENDED("SESSION_001", HttpStatus.BAD_REQUEST, "이미 종료된 교시입니다."),
    SESSION_ALREADY_IN_PROGRESS("SESSION_002", HttpStatus.BAD_REQUEST, "진행 중인 교시를 먼저 끝내 주세요."),
    NOT_ATTENDING("SESSION_003", HttpStatus.BAD_REQUEST, "하교한 뒤에는 교시를 시작할 수 없어요. 시간표를 다시 설정해 주세요."),
    TARGET_ALREADY_REACHED("SESSION_004", HttpStatus.BAD_REQUEST, "목표 교시를 다 채웠어요. 점심시간 뒤 자율 교시로 진행해 주세요."),
    SELF_STUDY_NOT_AVAILABLE("SESSION_005", HttpStatus.BAD_REQUEST, "목표 교시와 점심시간을 마친 뒤에 자율 교시를 할 수 있어요."),
    ALREADY_ON_TOILET("SESSION_006", HttpStatus.BAD_REQUEST, "이미 화장실 자리 비움 중입니다."),
    NO_TOILET_CHANCE("SESSION_007", HttpStatus.BAD_REQUEST, "또 가? 50분 공부해야 다시 쓸 수 있어."),
    NOT_ON_TOILET("SESSION_008", HttpStatus.BAD_REQUEST, "화장실 이용 중인 상태가 아닙니다."),
    ON_TOILET_CANNOT_END("SESSION_009", HttpStatus.BAD_REQUEST, "화장실에서 복귀한 뒤 교시를 끝낼 수 있어요."),


    // Award
    AWARD_NOT_EARNED("AWARD_001", HttpStatus.BAD_REQUEST, "보유하지 않은 상장입니다."),
    NO_RANKING_DATA("AWARD_002", HttpStatus.NOT_FOUND, "지난달 공부 기록이 없습니다."),
    NOTIFICATION_REQUIRED("AWARD_003", HttpStatus.FORBIDDEN, "불시점검 알림을 허용해야 이용할 수 있습니다."),
    AWARD_ALREADY_EARNED("AWARD_004", HttpStatus.BAD_REQUEST, "이미 획득한 상장입니다.");

    private final String code;
    private final HttpStatus status;
    private final String message;
}
