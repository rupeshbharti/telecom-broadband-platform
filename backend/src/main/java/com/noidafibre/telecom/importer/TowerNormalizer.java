package com.noidafibre.telecom.importer;

import com.noidafibre.telecom.entity.Tower;
import com.noidafibre.telecom.repository.TowerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.regex.Pattern;

@Component
@RequiredArgsConstructor
public class TowerNormalizer {

    private static final Pattern MULTI_SEP = Pattern.compile("[\\s_]+");
    private static final Pattern LEADING_ZEROS_IN_SEGMENT = Pattern.compile("(?<=-)0+(?=\\d{2,})");

    private final TowerRepository towerRepository;

    public record TowerResolution(Tower tower, String rawTowerCode, String matchStatus) {}

    public TowerResolution resolve(String rawTowerCode) {
        if (rawTowerCode == null || rawTowerCode.isBlank()) {
            return new TowerResolution(null, null, "NONE");
        }
        String trimmed = rawTowerCode.trim();

        Optional<Tower> exact = towerRepository.findByTowerCodeIgnoreCase(trimmed);
        if (exact.isPresent()) {
            return new TowerResolution(exact.get(), trimmed, "MATCHED");
        }

        String normalized = normalizeCode(trimmed);
        if (!normalized.equalsIgnoreCase(trimmed)) {
            Optional<Tower> fuzzy = towerRepository.findByTowerCodeIgnoreCase(normalized);
            if (fuzzy.isPresent()) {
                return new TowerResolution(fuzzy.get(), trimmed, "MATCHED_FUZZY");
            }
        }

        return new TowerResolution(null, trimmed, "UNMATCHED");
    }

    public static String normalizeCode(String raw) {
        if (raw == null) {
            return "";
        }
        String upper = raw.trim().toUpperCase();
        String hyphenated = MULTI_SEP.matcher(upper).replaceAll("-");
        return LEADING_ZEROS_IN_SEGMENT.matcher(hyphenated).replaceAll("");
    }
}
