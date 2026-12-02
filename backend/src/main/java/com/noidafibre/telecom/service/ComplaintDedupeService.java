package com.noidafibre.telecom.service;

import com.noidafibre.telecom.entity.Complaint;
import com.noidafibre.telecom.repository.ComplaintRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.OffsetDateTime;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class ComplaintDedupeService {

    public static final long DEDUPE_WINDOW_SECONDS = 1800L; // 30 minutes
    private static final List<String> ACTIVE_STATUSES = List.of("OPEN", "IN_PROGRESS");

    private final ComplaintRepository complaintRepository;

    public String computeDedupeKey(Long subscriberId, String towerIdentifier, String category, OffsetDateTime timestamp) {
        long bucket = timestamp.toEpochSecond() / DEDUPE_WINDOW_SECONDS;
        String normTower = towerIdentifier == null ? "NONE" : towerIdentifier.trim().toUpperCase();
        String normCategory = category == null ? "GENERAL" : category.trim().toUpperCase();
        String payload = subscriberId + "|" + normTower + "|" + normCategory + "|" + bucket;
        return sha256Hex(payload);
    }

    public Optional<Complaint> findOpenDuplicate(String dedupeKey, OffsetDateTime now) {
        OffsetDateTime windowStart = now.minusSeconds(DEDUPE_WINDOW_SECONDS);
        return complaintRepository
                .findFirstByDedupeKeyAndStatusInAndCreatedAtAfterAndDeletedAtIsNullOrderByCreatedAtAsc(
                        dedupeKey, ACTIVE_STATUSES, windowStart);
    }

    private static String sha256Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm not available", e);
        }
    }
}
