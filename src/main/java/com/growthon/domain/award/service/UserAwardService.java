package com.growthon.domain.award.service;

import com.growthon.domain.award.dto.UserAwardDTO.*;
import com.growthon.domain.award.entity.UserAward;
import com.growthon.domain.award.enums.AwardCode;
import com.growthon.domain.award.repository.UserAwardRepository;
import com.growthon.domain.record.entity.DailyRecord;
import com.growthon.domain.record.repository.DailyRecordRepository;
import com.growthon.domain.user.entity.User;
import com.growthon.domain.user.repository.UserRepository;
import com.growthon.global.exception.BadRequestException;
import com.growthon.global.exception.ErrorCode;
import com.growthon.global.exception.ForbiddenException;
import com.growthon.global.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserAwardService {

    private final UserAwardRepository userAwardRepository;
    private final UserRepository userRepository;
    private final DailyRecordRepository dailyRecordRepository;

    // 상장 타이틀 수정
    @Transactional
    public EquippedTitleResponse updateEquipTitle(Long userId, EquipTitleRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException(ErrorCode.USER_NOT_FOUND));

        // 알림 비허용 상태라면 예외 발생
        if (!user.isNotificationAllowed()) {
            throw new ForbiddenException(ErrorCode.NOTIFICATION_REQUIRED);
        }

        // 보유하지 않은 상장이라면 예외 발생
        if (!userAwardRepository.existsByUserAndAwardCode(user, request.getAwardCode())) {
            throw new BadRequestException(ErrorCode.AWARD_NOT_EARNED);
        }

        String title = request.getAwardCode().getTitle();
        user.updateEquippedTitle(title);

        return EquippedTitleResponse.builder()
                .awardCode(request.getAwardCode())
                .equippedTitle(user.getEquippedTitle())
                .build();
    }

    // 상장 타이틀 해제
    @Transactional
    public EquippedTitleResponse deleteEquippedTitle(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException(ErrorCode.USER_NOT_FOUND));

        user.updateEquippedTitle(null);

        return EquippedTitleResponse.builder()
                .awardCode(null)
                .equippedTitle(null)
                .build();
    }

    // 게시판(도전과제/상장) 목록 조회
    public AwardBoardListResponse getAwardBoard(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException(ErrorCode.USER_NOT_FOUND));

        // 알림 허용 여부 확인
        boolean notificationAllowed = user.isNotificationAllowed();

        // 얻은 상장 코드 리스트 만들기
        List<AwardCode> earnedCodes = userAwardRepository.findAllByUser(user).stream()
                .map(UserAward::getAwardCode)
                .toList();

        // 개별 상장 목록 생성
        List<AwardBoardResponse> awards = Arrays.stream(AwardCode.values())
                .map(awardCode -> AwardBoardResponse.builder()
                        .awardCode(awardCode)
                        .challenge(awardCode.getChallenge())
                        .condition(awardCode.getCondition())
                        .title(awardCode.getTitle())
                        .isEarned(earnedCodes.contains(awardCode))
                        .isEquipped(awardCode.getTitle().equals(user.getEquippedTitle()))
                        .build())
                .toList();

        return AwardBoardListResponse.builder()
                .notificationAllowed(notificationAllowed)
                .awards(awards)
                .pinnedAward(getPinnedAwardProgress(user))
                .build();
    }

    // 이달의 공부왕 랭킹 조회
    public MonthlyRankingBoardResponse getMonthlyStudyRanking(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException(ErrorCode.USER_NOT_FOUND));

        boolean notificationAllowed = user.isNotificationAllowed();

        LocalDate today = LocalDate.now();
        List<MonthlyRank> sortedRanks = sortingMonthlyRanks(today);

        // 내 순위 찾기
        MonthlyRank myRank = null;
        if (notificationAllowed) {
            for (MonthlyRank current : sortedRanks) {
                if (current.getUserId().equals(userId)) {
                    myRank = current;
                    break;
                }
            }
        }

        // 내 공부 시간이 0분인 경우
        if (myRank == null) {
            myRank = MonthlyRank.builder()
                    .userId(user.getId())
                    .rank(null)
                    .name(user.getName())
                    .equippedTitle(user.getEquippedTitle())
                    .monthlyStudyMinutes(0)
                    .build();
        }

        return MonthlyRankingBoardResponse.builder()
                .notificationAllowed(notificationAllowed)
                .month(today.getMonthValue())
                .rankings(sortedRanks)
                .myRank(myRank)
                .build();
    }

    // 상장 조건 만족 여부를 확인하고 저장
    @Transactional
    public List<AwardCode> checkAndGrantAwards(User user, DailyRecord dailyRecord) {
        // 알림 비허용 시 빈리스트 반환
        if (!user.isNotificationAllowed()) {
            return List.of();
        }

        List<AwardCode> newAwards = new ArrayList<>();

        // 노력상
        if (dailyRecord.getCompletedPeriods() >= AwardCode.EFFORT.getTargetValue()) {
            grantIfNotEarned(user, AwardCode.EFFORT, newAwards);
        }

        // 성실상 (10시간/30시간/50시간)
        int totalMinutes = user.getTotalStudyMinutes();

        if (totalMinutes >= AwardCode.DILIGENCE_10H.getTargetValue() * 60) {
            grantIfNotEarned(user, AwardCode.DILIGENCE_10H, newAwards);
        }
        if (totalMinutes >= AwardCode.DILIGENCE_30H.getTargetValue() * 60) {
            grantIfNotEarned(user, AwardCode.DILIGENCE_30H, newAwards);
        }
        if (totalMinutes >= AwardCode.DILIGENCE_50H.getTargetValue() * 60) {
            grantIfNotEarned(user, AwardCode.DILIGENCE_50H, newAwards);
        }

        // 모범상
        if (user.getNoWarningPeriods() >= AwardCode.EXEMPLARY.getTargetValue()) {
            grantIfNotEarned(user, AwardCode.EXEMPLARY, newAwards);
        }

        // 개근상
        if (user.getAttendanceDays() >= AwardCode.PERFECT_ATTENDANCE.getTargetValue()) {
            grantIfNotEarned(user, AwardCode.PERFECT_ATTENDANCE, newAwards);
        }

        // 향상상
        LocalDate today = LocalDate.now();

        LocalDate thisWeekStart = today.with(DayOfWeek.MONDAY); // 이번 주 월요일
        LocalDate thisWeekEnd = today.with(DayOfWeek.SUNDAY); // 이번 주 일요일

        LocalDate lastWeekStart = thisWeekStart.minusWeeks(1); // 지난 주 월요일
        LocalDate lastWeekEnd = thisWeekEnd.minusWeeks(1); // 지난 주 일요일

        int thisWeekMinutes = dailyRecordRepository
                .findAllByUserAndStudyDateBetween(user, thisWeekStart, thisWeekEnd)
                .stream()
                .mapToInt(DailyRecord::getTodayFocusMinutes)
                .sum();

        int lastWeekMinutes = dailyRecordRepository
                .findAllByUserAndStudyDateBetween(user, lastWeekStart, lastWeekEnd)
                .stream()
                .mapToInt(DailyRecord::getTodayFocusMinutes)
                .sum();

        if (lastWeekMinutes > 0 && thisWeekMinutes > lastWeekMinutes) {
            grantIfNotEarned(user, AwardCode.IMPROVEMENT, newAwards);
        }

        // 고정한 도전과제를 달성하면 해제
        if (user.getPinnedAwardCode() != null && newAwards.contains(user.getPinnedAwardCode())) {
            user.updatePinnedAwardCode(null);
        }

        return newAwards;
    }

    // 학업우수상
    // 매 달 1일 마다 공부 시간 1위에게 상장 지급
    @Scheduled(cron = "0 0 0 1 * *")
    @Transactional
    public void grantAcademicExcellence() {
        LocalDate today = LocalDate.now();
        List<MonthlyRank> lastMonthRanks = sortingMonthlyRanks(today.minusMonths(1));

        if (lastMonthRanks.isEmpty()) {
            throw new NotFoundException(ErrorCode.NO_RANKING_DATA); // return;
        }

        Long topUserId = lastMonthRanks.get(0).getUserId();
        User topUser = userRepository.findById(topUserId)
                .orElseThrow(() -> new NotFoundException(ErrorCode.USER_NOT_FOUND));

        // 고정한 도전과제를 달성하면 해제
        if (topUser.getPinnedAwardCode() == AwardCode.ACADEMIC_EXCELLENCE) {
            topUser.updatePinnedAwardCode(null);
        }

        // 학업우수상 지급
        if (!userAwardRepository.existsByUserAndAwardCode(topUser, AwardCode.ACADEMIC_EXCELLENCE)) {
            userAwardRepository.save(UserAward.builder()
                    .user(topUser)
                    .awardCode(AwardCode.ACADEMIC_EXCELLENCE)
                    .earnedAt(today)
                    .build());
        }
    }

    // 도전과제 고정
    @Transactional
    public PinnedAwardResponse updatePinAward(Long userId, PinAwardRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException(ErrorCode.USER_NOT_FOUND));

        if (!user.isNotificationAllowed()) {
            throw new ForbiddenException(ErrorCode.NOTIFICATION_REQUIRED);
        }

        // 이미 달성한 상장은 고정 불가
        if (userAwardRepository.existsByUserAndAwardCode(user, request.getAwardCode())) {
            throw new BadRequestException(ErrorCode.AWARD_ALREADY_EARNED);
        }

        user.updatePinnedAwardCode(request.getAwardCode());

        return getPinnedAwardProgress(user);
    }

    // 도전과제 해제
    @Transactional
    public PinnedAwardResponse deletePinAward(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException(ErrorCode.USER_NOT_FOUND));

        user.updatePinnedAwardCode(null);

        return PinnedAwardResponse.builder()
                .pinnedAwardCode(null)
                .title(null)
                .challenge(null)
                .condition(null)
                .currentValue(null)
                .targetValue(null)
                .build();
    }

    // 보유하지 않은 상장이면 DB에 저장하고 새로 획득한 목록에 추가하는 메서드
    private void grantIfNotEarned(User user, AwardCode awardCode, List<AwardCode> newAwards) {
        if (!userAwardRepository.existsByUserAndAwardCode(user, awardCode)) {
            UserAward userAward = UserAward.builder()
                    .user(user)
                    .awardCode(awardCode)
                    .earnedAt(LocalDate.now())
                    .build();
            userAwardRepository.save(userAward);
            newAwards.add(awardCode);
        }
    }

    // 월 별 공부 시간 랭킹 내림차순 정렬
    private List<MonthlyRank> sortingMonthlyRanks(LocalDate targetDate) {
        LocalDate monthStart = targetDate.withDayOfMonth(1); // 해당 월 1일
        LocalDate monthEnd = targetDate.withDayOfMonth(targetDate.lengthOfMonth()); // 해당 월 말일

        // 이번 달 전체 기록 조회 후 유저별 총 공부 시간 계산
        Map<User, Integer> monthlyMinutesByUser = dailyRecordRepository.findAllByStudyDateBetween(monthStart, monthEnd).stream()
                .collect(Collectors.groupingBy(
                        DailyRecord::getUser, // 사용자 별로 그룹화
                        Collectors.summingInt(DailyRecord::getTodayFocusMinutes) // 사용자 별 공부 시간 총합 계산
                ));

        // 공부 시간 순으로 내림차순 정렬
        List<MonthlyRank> sortedRanks = monthlyMinutesByUser.keySet().stream()
                .filter(u -> u.isNotificationAllowed() && monthlyMinutesByUser.get(u) > 0) // 알림 허용 & 0분 초과 사용자만 포함
                .map(u -> MonthlyRank.builder()
                        .userId(u.getId())
                        .name(u.getName())
                        .equippedTitle(u.getEquippedTitle())
                        .monthlyStudyMinutes(monthlyMinutesByUser.get(u))
                        .build())
                .sorted((a, b) -> b.getMonthlyStudyMinutes() - a.getMonthlyStudyMinutes()) // 공부 시간 내림차순 정렬
                .toList();

        // 1위부터 순위 부여
        for (int i = 0; i < sortedRanks.size(); i++) {
            sortedRanks.get(i).updateRank(i + 1);
        }

        return sortedRanks;
    }

    // 오늘 획득한 상장 목록 조회
    public List<TodayEarnedAwardResponse> getTodayEarnedAwards(User user) {
        // 알림 비허용 시 빈리스트 반환
        if (!user.isNotificationAllowed()) {
            return List.of();
        }

        return userAwardRepository.findAllByUserAndEarnedAt(user, LocalDate.now()).stream()
                .map(userAward -> TodayEarnedAwardResponse.builder()
                        .awardCode(userAward.getAwardCode())
                        .challenge(userAward.getAwardCode().getChallenge())
                        .condition(userAward.getAwardCode().getCondition())
                        .title(userAward.getAwardCode().getTitle())
                        .build())
                .toList();
    }

    // 현재 진행률 계산
    private PinnedAwardResponse getPinnedAwardProgress(User user) {
        AwardCode code = user.getPinnedAwardCode();
        if (code == null) {
            return null;
        }

        Integer currentValue = null;
        Double targetValue = null;

        switch (code) {
            case DILIGENCE_10H, DILIGENCE_30H, DILIGENCE_50H -> {
                currentValue = user.getTotalStudyMinutes();
                targetValue = code.getTargetValue() * 60;
            }
            case EXEMPLARY -> {
                currentValue = user.getNoWarningPeriods();
                targetValue = code.getTargetValue();
            }
            case PERFECT_ATTENDANCE -> {
                currentValue = user.getAttendanceDays();
                targetValue = code.getTargetValue();
            }
            default -> {
            }
        }

        return PinnedAwardResponse.builder()
                .pinnedAwardCode(code)
                .title(code.getTitle())
                .challenge(code.getChallenge())
                .condition(code.getCondition())
                .currentValue(currentValue)
                .targetValue(targetValue)
                .build();
    }
}
