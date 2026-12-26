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
    @Transactional
    public SignupResponse signup(SignupRequest request) {
        if (userRepository.existsByLoginId(request.getLoginId())) {
            throw new ConflictException(ErrorCode.DUPLICATE_LOGIN_ID);          // 409 USER_002
        }

        User user = User.builder()
                .loginId(request.getLoginId())
                .name(request.getName().trim())                                // .trim() : 이름 앞뒤 공백을 지워줌
                .password(passwordEncoder.encode(request.getPassword()))       // passwordEncoder.encode() : 비밀번호를 BCrypt로 암호화. 1234 -> #2adew2@5#%@ 같은 60자 문자열이 됨
                .build();

        try {
            // 두 명이 같은 아이디로 동시에 가입할 때를 대비해 바로 flush해서 unique 제약 확인
            userRepository.saveAndFlush(user);                            // saveAndFlush: 회원가입에서 확인했는데 또 확인하는 이유 : 두 사람이 거의 동시에 같은 아이디로 가입하면 통과 가능하기 떄문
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
            userId = jwtProvider.getUserIdFromRefreshToken(request.getRefreshToken());  // getUserIdFromRefreshToken()
        } catch (JwtException | IllegalArgumentException e) {                           // : 1. 서명(우리 서버의 JWT_SECRET으로 만든 토큰이 맞는지)
            throw new UnauthorizedException(ErrorCode.INVALID_REFRESH_TOKEN);           // : 2. 만료(시간이 지나지 않았는지)
        }                                                                               // : 3. type(Access 토큰을 넣은 건 아닌지) 총 3가지 확인
            // 하나라도 틀리면 JwtException, 토큰이 비어있거나 틀리면 IllegalArgumentException.
            // -> 두 예외를 '|'로 한 번에 잡아서 모두 401(INVALID_REFRESH_TOKEN)로 반환
            // 안 잡으면 GlobalExceptionHandler의 마지막 처리로 가서 500 반환

        User user = userRepository.findById(userId)           // 토큰은 맞는데 그 사이 탈퇴한 사용자일 수 있기 때문에 한 번 더 확인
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
