package com.noidafibre.telecom.service;

import com.noidafibre.telecom.dto.RechargeDto;
import com.noidafibre.telecom.entity.Subscriber;
import com.noidafibre.telecom.entity.UsageRecord;
import com.noidafibre.telecom.importer.TowerNormalizer;
import com.noidafibre.telecom.mapper.RechargeMapper;
import com.noidafibre.telecom.repository.UsageRecordRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class UsageService {

    private final UsageRecordRepository usageRecordRepository;
    private final SubscriberService subscriberService;
    private final TowerNormalizer towerNormalizer;
    private final RechargeMapper rechargeMapper;

    @Transactional(readOnly = true)
    public RechargeDto.UsageSummaryResponse getUsageSummary(Long subscriberId, LocalDate startDate, LocalDate endDate) {
        subscriberService.findActiveByIdOrThrow(subscriberId);
        LocalDate end = endDate != null ? endDate : LocalDate.now();
        LocalDate start = startDate != null ? startDate : end.minusDays(30);

        List<UsageRecord> records = usageRecordRepository
                .findBySubscriberIdAndUsageDateBetweenOrderByUsageDateDesc(subscriberId, start, end);

        BigDecimal totalMb = records.stream()
                .map(UsageRecord::getDataUsedMb)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        int totalSessions = records.stream()
                .mapToInt(UsageRecord::getSessionCount)
                .sum();

        BigDecimal avgDailyMb = records.isEmpty()
                ? BigDecimal.ZERO
                : totalMb.divide(BigDecimal.valueOf(records.size()), 2, RoundingMode.HALF_UP);

        UsageRecord peak = records.stream()
                .max(Comparator.comparing(UsageRecord::getDataUsedMb))
                .orElse(null);

        List<RechargeDto.UsageRecordDto> dtos = records.stream()
                .map(rechargeMapper::toUsageDto)
                .toList();

        return new RechargeDto.UsageSummaryResponse(
                subscriberId,
                start,
                end,
                totalMb,
                avgDailyMb,
                peak != null ? peak.getUsageDate() : null,
                peak != null ? peak.getDataUsedMb() : BigDecimal.ZERO,
                totalSessions,
                dtos
        );
    }

    @Transactional
    public RechargeDto.UsageRecordDto ingestUsageRecord(
            Long subscriberId, String rawTowerCode, LocalDate usageDate, BigDecimal dataUsedMb, int sessionCount) {
        Subscriber sub = subscriberService.findActiveByIdOrThrow(subscriberId);
        var towerRes = towerNormalizer.resolve(rawTowerCode);

        UsageRecord record = UsageRecord.builder()
                .subscriber(sub)
                .tower(towerRes.tower())
                .rawTowerCode(towerRes.rawTowerCode())
                .usageDate(usageDate != null ? usageDate : LocalDate.now())
                .dataUsedMb(dataUsedMb)
                .sessionCount(sessionCount > 0 ? sessionCount : 1)
                .build();

        return rechargeMapper.toUsageDto(usageRecordRepository.save(record));
    }
}
