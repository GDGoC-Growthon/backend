package com.growthon.domain.award.repository;

import com.growthon.domain.award.entity.UserAward;
import com.growthon.domain.award.enums.AwardCode;
import com.growthon.domain.user.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface UserAwardRepository extends JpaRepository<UserAward, Long> {
    List<UserAward> findAllByUser(User user); // 사용자가 보유한 모든 상장 목록 조회
    boolean existsByUserAndAwardCode(User user, AwardCode awardCode); // 특정 상장 보유 확인
    List<UserAward> findAllByUserAndEarnedAt(User user, LocalDate earnedAt); // 오늘 새로 획득한 상장 조회
}
