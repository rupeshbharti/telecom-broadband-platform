package com.noidafibre.telecom.service;

import com.noidafibre.telecom.dto.ImportDto;
import com.noidafibre.telecom.entity.*;
import com.noidafibre.telecom.exception.BusinessValidationException;
import com.noidafibre.telecom.importer.CircleInferenceNormalizer;
import com.noidafibre.telecom.importer.TowerNormalizer;
import com.noidafibre.telecom.repository.*;
import lombok.RequiredArgsConstructor;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CsvImportService {

    private static final long MAX_FILE_BYTES = 10L * 1024 * 1024; // 10 MB

    private final SubscriberRepository subscriberRepository;
    private final PlanRepository planRepository;
    private final RechargeRepository rechargeRepository;
    private final UsageRecordRepository usageRecordRepository;
    private final ComplaintRepository complaintRepository;
    private final ImportRejectionRepository rejectionRepository;
    private final CircleInferenceNormalizer circleNormalizer;
    private final TowerNormalizer towerNormalizer;
    private final ComplaintDedupeService dedupeService;
    private final AuditService auditService;

    @Transactional
    public ImportDto.Summary importCsv(MultipartFile file, String actor) {
        if (file == null || file.isEmpty()) {
            throw new BusinessValidationException("CSV file is empty");
        }
        if (file.getSize() > MAX_FILE_BYTES) {
            throw new BusinessValidationException("CSV file exceeds 10 MB limit");
        }

        String batchId = "BATCH-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        int total = 0;
        int accepted = 0;
        int rejected = 0;
        int duplicateSkipped = 0;
        int inferredCircle = 0;
        int unmatchedTower = 0;

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8));
             CSVParser parser = CSVFormat.DEFAULT.builder()
                     .setHeader()
                     .setSkipHeaderRecord(true)
                     .setTrim(true)
                     .setIgnoreEmptyLines(true)
                     .build()
                     .parse(reader)) {

            for (CSVRecord record : parser) {
                total++;
                int rowNum = (int) record.getRecordNumber();
                try {
                    String type = get(record, "recordType").toUpperCase();
                    switch (type) {
                        case "RECHARGE" -> {
                            var outcome = processRecharge(record);
                            if (outcome == RowOutcome.DUPLICATE_SKIPPED) {
                                duplicateSkipped++;
                            } else {
                                accepted++;
                                if (outcome == RowOutcome.ACCEPTED_INFERRED) inferredCircle++;
                            }
                        }
                        case "USAGE" -> {
                            boolean unmatched = processUsage(record);
                            accepted++;
                            if (unmatched) unmatchedTower++;
                        }
                        case "COMPLAINT" -> {
                            boolean unmatched = processComplaint(record);
                            accepted++;
                            if (unmatched) unmatchedTower++;
                        }
                        default -> throw new IllegalArgumentException("Unsupported recordType: " + type);
                    }
                } catch (Exception ex) {
                    rejected++;
                    rejectionRepository.save(ImportRejection.builder()
                            .batchId(batchId)
                            .rowNumber(rowNum)
                            .rawContent(record.toString())
                            .reason(truncate(ex.getMessage(), 250))
                            .build());
                }
            }
        } catch (IOException e) {
            throw new BusinessValidationException("Failed to read CSV stream: " + e.getMessage());
        }

        auditService.log("CSV_IMPORT", null, "IMPORT", actor,
                "Batch " + batchId + " total=" + total + " accepted=" + accepted + " rejected=" + rejected);

        return new ImportDto.Summary(
                batchId, total, accepted, rejected, duplicateSkipped, inferredCircle, unmatchedTower);
    }

    private enum RowOutcome { ACCEPTED, ACCEPTED_INFERRED, DUPLICATE_SKIPPED }

    private RowOutcome processRecharge(CSVRecord record) {
        String paymentRef = getRequired(record, "paymentRef");
        if (rechargeRepository.findByPaymentRef(paymentRef).isPresent()) {
            return RowOutcome.DUPLICATE_SKIPPED;
        }

        Subscriber sub = findSubscriber(getRequired(record, "accountNumber"));
        Plan plan = planRepository.findByCodeIgnoreCase(getRequired(record, "planCode"))
                .orElseThrow(() -> new IllegalArgumentException("Unknown planCode: " + get(record, "planCode")));

        BigDecimal amount = parsePositiveDecimal(getRequired(record, "amount"), "amount");
        String rawCircle = get(record, "circleCode");
        var circleRes = circleNormalizer.resolve(rawCircle, sub, null);

        rechargeRepository.save(Recharge.builder()
                .subscriber(sub)
                .plan(plan)
                .circle(circleRes.circle())
                .circleInferred(circleRes.inferred())
                .amount(amount)
                .status("SUCCESS")
                .paymentRef(paymentRef)
                .build());

        return circleRes.inferred() ? RowOutcome.ACCEPTED_INFERRED : RowOutcome.ACCEPTED;
    }

    private boolean processUsage(CSVRecord record) {
        Subscriber sub = findSubscriber(getRequired(record, "accountNumber"));
        LocalDate usageDate = parseDate(getRequired(record, "date"));
        BigDecimal dataUsedMb = parsePositiveDecimal(getRequired(record, "dataUsedMb"), "dataUsedMb");
        String rawTower = get(record, "towerCode");
        var towerRes = towerNormalizer.resolve(rawTower);

        usageRecordRepository.save(UsageRecord.builder()
                .subscriber(sub)
                .tower(towerRes.tower())
                .rawTowerCode(towerRes.rawTowerCode())
                .usageDate(usageDate)
                .dataUsedMb(dataUsedMb)
                .sessionCount(1)
                .build());

        return "UNMATCHED".equals(towerRes.matchStatus());
    }

    private boolean processComplaint(CSVRecord record) {
        Subscriber sub = findSubscriber(getRequired(record, "accountNumber"));
        String category = getRequired(record, "category").toUpperCase();
        String description = getRequired(record, "description");
        if (description.length() < 10) {
            throw new IllegalArgumentException("Complaint description too short (<10 chars)");
        }
        String source = get(record, "source").isBlank() ? "CALL_CENTRE" : get(record, "source").toUpperCase();
        var towerRes = towerNormalizer.resolve(get(record, "towerCode"));

        OffsetDateTime now = OffsetDateTime.now();
        String towerIdent = towerRes.tower() != null
                ? String.valueOf(towerRes.tower().getId())
                : towerRes.rawTowerCode();
        String dedupeKey = dedupeService.computeDedupeKey(sub.getId(), towerIdent, category, now);
        Optional<Complaint> parentOpt = dedupeService.findOpenDuplicate(dedupeKey, now);

        complaintRepository.save(Complaint.builder()
                .subscriber(sub)
                .tower(towerRes.tower())
                .rawTowerCode(towerRes.rawTowerCode())
                .category(category)
                .description(description)
                .source(source)
                .dedupeKey(dedupeKey)
                .status(parentOpt.isPresent() ? "DUPLICATE" : "OPEN")
                .parentComplaint(parentOpt.orElse(null))
                .build());

        return "UNMATCHED".equals(towerRes.matchStatus());
    }

    private Subscriber findSubscriber(String accountNumber) {
        return subscriberRepository.findByAccountNumberAndDeletedAtIsNull(accountNumber.toUpperCase())
                .orElseThrow(() -> new IllegalArgumentException("Unknown subscriber: " + accountNumber));
    }

    private static String get(CSVRecord record, String col) {
        return record.isMapped(col) ? record.get(col).trim() : "";
    }

    private static String getRequired(CSVRecord record, String col) {
        String val = get(record, col);
        if (val.isBlank()) {
            throw new IllegalArgumentException("Missing required column: " + col);
        }
        return val;
    }

    private static BigDecimal parsePositiveDecimal(String val, String field) {
        try {
            BigDecimal num = new BigDecimal(val);
            if (num.compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException(field + " must be positive: " + val);
            }
            return num;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid number for " + field + ": " + val);
        }
    }

    private static LocalDate parseDate(String val) {
        try {
            return LocalDate.parse(val);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Invalid ISO date: " + val);
        }
    }

    private static String truncate(String s, int max) {
        if (s == null) return "Unknown error";
        return s.length() <= max ? s : s.substring(0, max);
    }
}
