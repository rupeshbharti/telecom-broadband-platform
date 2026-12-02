package com.noidafibre.telecom.importer;

import com.noidafibre.telecom.entity.Subscriber;
import com.noidafibre.telecom.entity.TelecomCircle;
import com.noidafibre.telecom.entity.Tower;
import com.noidafibre.telecom.exception.ResourceNotFoundException;
import com.noidafibre.telecom.repository.TelecomCircleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CircleInferenceNormalizer {

    public static final String SENTINEL_UNK = "UNK";

    private final TelecomCircleRepository circleRepository;

    public record CircleResolution(TelecomCircle circle, boolean inferred) {}

    public CircleResolution resolve(String rawCircleCode, Subscriber subscriber, Tower tower) {
        if (rawCircleCode != null && !rawCircleCode.isBlank()) {
            var direct = circleRepository.findByCodeIgnoreCase(rawCircleCode.trim().toUpperCase());
            if (direct.isPresent()) {
                return new CircleResolution(direct.get(), false);
            }
        }

        if (subscriber != null && subscriber.getCircle() != null) {
            return new CircleResolution(subscriber.getCircle(), true);
        }

        if (tower != null && tower.getCircle() != null) {
            return new CircleResolution(tower.getCircle(), true);
        }

        TelecomCircle unk = circleRepository.findByCodeIgnoreCase(SENTINEL_UNK)
                .orElseThrow(() -> new ResourceNotFoundException("Sentinel circle UNK not found in database"));
        return new CircleResolution(unk, true);
    }
}
