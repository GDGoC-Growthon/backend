package com.growthon.domain.record.repository;

import com.growthon.domain.record.entity.DailyRecord;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DailyRecordRepository extends JpaRepository<DailyRecord, Long> {
}
