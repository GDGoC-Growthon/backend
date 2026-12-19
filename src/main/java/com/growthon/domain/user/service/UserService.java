package com.growthon.domain.user.service;

import com.growthon.domain.user.dto.UserDto.NotificationResponse;
import com.growthon.domain.user.dto.UserDto.NotificationRequest;
import com.growthon.domain.user.dto.UserDto.BlackboardResponse;
import com.growthon.domain.user.dto.UserDto.BlackboardRequest;
import com.growthon.domain.user.dto.UserDto.LoginRequest;
import com.growthon.domain.user.dto.UserDto.ReissueRequest;
import com.growthon.domain.user.dto.UserDto.SignupRequest;
import com.growthon.domain.user.dto.UserDto.TokenResponse;
import com.growthon.domain.user.dto.UserDto.SignupResponse;
import com.growthon.domain.user.entity.User;
import com.growthon.domain.user.repository.UserRepository;
import com.growthon.global.exception.ConflictException;
import com.growthon.global.exception.ErrorCode;
import com.growthon.global.exception.NotFoundException;
import com.growthon.global.exception.UnauthorizedException;
import com.growthon.global.jwt.JwtProvider;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtProvider jwtProvider;

    // 회원가입 (신입생이에요 → 입학원서 제출 → 학생증 발급)
    // 가입이 끝나면 바로 로그인된 상태로 토큰까지 내려줌
    @Transactional
    public SignupResponse signup(SignupRequest request) {
        if (userRepository.existsByLoginId(request.getLoginId())) {
            throw new ConflictException(ErrorCode.DUPLICATE_LOGIN_ID);          // 409 USER_002
        }

        User user = User.builder()
                .loginId(request.getLoginId())
                .name(request.getName().trim())
                .password(passwordEncoder.encode(request.getPassword()))
                .build();

        try {
            // 두 명이 같은 아이디로 동시에 가입할 때를 대비해 바로 flush해서 unique 제약 확인
            userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            throw new ConflictException(ErrorCode.DUPLICATE_LOGIN_ID);
        }

        return SignupResponse.builder()
                .userId(user.getId())
                .loginId(user.getLoginId())
                .name(user.getName())
                .build();
    }

    // 로그인 (등교하기)
    public TokenResponse login(LoginRequest request) {
        User user = userRepository.findByLoginId(request.getLoginId())
                .orElseThrow(() -> new UnauthorizedException(ErrorCode.INVALID_CREDENTIALS));  // 401 AUTH_002

        // 아이디가 틀린 건지 비밀번호가 틀린 건지 알려주지 않음 (같은 에러)
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new UnauthorizedException(ErrorCode.INVALID_CREDENTIALS);
        }

        return issueTokens(user);
    }

    // 토큰 재발급 (accessToken 만료 시, 또는 이미 로그인된 유저가 앱을 다시 열었을 때)
    public TokenResponse reissue(ReissueRequest request) {
        Long userId;
        // 서명/만료 오류 → AUTH_005, access 토큰을 넣은 경우 → AUTH_004
        try {
            userId = jwtProvider.getUserIdFromRefreshToken(request.getRefreshToken());
        } catch (JwtException | IllegalArgumentException e) {
            throw new UnauthorizedException(ErrorCode.INVALID_REFRESH_TOKEN);
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException(ErrorCode.USER_NOT_FOUND));

        return issueTokens(user);
    }

    // 칠판 API - 조회
    public BlackboardResponse getBlackboard(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException(ErrorCode.USER_NOT_FOUND));

        return BlackboardResponse.builder()
                .goalText(user.getGoalText())
                .dDayDate(user.getDDayDate())
                .dDay(user.calculateDDay())
                .build();
    }

    // 칠판 API - 수정
    @Transactional
    public BlackboardResponse updateBlackboard(Long userId, BlackboardRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException(ErrorCode.USER_NOT_FOUND));

        user.updateBlackboard(request.getGoalText(), request.getDDayDate());

        return BlackboardResponse.builder()
                .goalText(user.getGoalText())
                .dDayDate(user.getDDayDate())
                .dDay(user.calculateDDay())
                .build();
    }

    // 불시점검 알림 설정 변경
    @Transactional
    public NotificationResponse updateNotification(Long userId, NotificationRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException(ErrorCode.USER_NOT_FOUND));

        user.updateNotificationAllowed(request.getNotificationAllowed());

        return NotificationResponse.builder()
                .notificationAllowed(user.isNotificationAllowed())
                .build();
    }

    private TokenResponse issueTokens(User user) {
        return TokenResponse.builder()
                .userId(user.getId())
                .name(user.getName())
                .accessToken(jwtProvider.createAccessToken(user.getId()))
                .refreshToken(jwtProvider.createRefreshToken(user.getId()))
                .build();
    }
}
