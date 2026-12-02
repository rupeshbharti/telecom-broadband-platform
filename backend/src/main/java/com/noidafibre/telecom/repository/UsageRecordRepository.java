package com.noidafibre.telecom.repository;

import com.noidafibre.telecom.entity.UsageRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface UsageRecordRepository extends JpaRepository<UsageRecord, Long> {
    List<UsageRecord> findBySubscriberIdAndUsageDateBetweenOrderByUsageDateDesc(
            Long subscriberId, LocalDate startDate, LocalDate endDate);

    List<UsageRecord> findBySubscriberIdOrderByUsageDateDesc(Long subscriberId);

    @Query("SELECT u.rawTowerCode, COUNT(u) FROM UsageRecord u WHERE u.tower IS NULL AND u.rawTowerCode IS NOT NULL GROUP BY u.rawTowerCode")
    List<Object[]> countUnmatchedTowers();

    @Modifying
    @Query("UPDATE UsageRecord u SET u.tower.id = :towerId WHERE u.tower IS NULL AND UPPER(TRIM(u.rawTowerCode)) = UPPER(TRIM(:rawCode))")
    int backfillTower(@Param("rawCode") String rawCode, @Param("towerId") Long towerId);
}
