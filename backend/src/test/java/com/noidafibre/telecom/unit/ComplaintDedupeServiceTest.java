package com.noidafibre.telecom.unit;

import com.noidafibre.telecom.entity.Complaint;
import com.noidafibre.telecom.repository.ComplaintRepository;
import com.noidafibre.telecom.service.ComplaintDedupeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ComplaintDedupeServiceTest {

    @Mock
    private ComplaintRepository complaintRepository;

    private ComplaintDedupeService dedupeService;

    @BeforeEach
    void setUp() {
        dedupeService = new ComplaintDedupeService(complaintRepository);
    }

    @Test
    void producesIdenticalKeyWithinSame30MinuteBucket() {
        OffsetDateTime t1 = OffsetDateTime.of(2026, 12, 1, 10, 5, 0, 0, ZoneOffset.UTC);
        OffsetDateTime t2 = OffsetDateTime.of(2026, 12, 1, 10, 25, 0, 0, ZoneOffset.UTC);

        String k1 = dedupeService.computeDedupeKey(1L, "NOIDA-SEC62-01", "LOS_RED_LIGHT", t1);
        String k2 = dedupeService.computeDedupeKey(1L, "noida-sec62-01", "los_red_light", t2);

        assertThat(k1).isEqualTo(k2).hasSize(64);
    }

    @Test
    void producesDifferentKeyAcrossDifferent30MinuteBuckets() {
        OffsetDateTime t1 = OffsetDateTime.of(2026, 12, 1, 10, 29, 0, 0, ZoneOffset.UTC);
        OffsetDateTime t2 = OffsetDateTime.of(2026, 12, 1, 10, 31, 0, 0, ZoneOffset.UTC);

        String k1 = dedupeService.computeDedupeKey(1L, "NOIDA-SEC62-01", "SLOW_SPEED", t1);
        String k2 = dedupeService.computeDedupeKey(1L, "NOIDA-SEC62-01", "SLOW_SPEED", t2);

        assertThat(k1).isNotEqualTo(k2);
    }

    @Test
    void findsExistingOpenParentComplaint() {
        Complaint parent = Complaint.builder().id(42L).status("OPEN").build();
        when(complaintRepository
                .findFirstByDedupeKeyAndStatusInAndCreatedAtAfterAndDeletedAtIsNullOrderByCreatedAtAsc(
                        eq("abc"), any(), any()))
                .thenReturn(Optional.of(parent));

        Optional<Complaint> found = dedupeService.findOpenDuplicate("abc", OffsetDateTime.now());

        assertThat(found).isPresent();
        assertThat(found.get().getId()).isEqualTo(42L);
    }
}
