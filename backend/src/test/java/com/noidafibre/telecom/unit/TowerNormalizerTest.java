package com.noidafibre.telecom.unit;

import com.noidafibre.telecom.entity.Tower;
import com.noidafibre.telecom.importer.TowerNormalizer;
import com.noidafibre.telecom.repository.TowerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TowerNormalizerTest {

    @Mock
    private TowerRepository towerRepository;

    private TowerNormalizer normalizer;

    @BeforeEach
    void setUp() {
        normalizer = new TowerNormalizer(towerRepository);
    }

    @Test
    void matchesExactTowerCode() {
        Tower tower = Tower.builder().id(1L).towerCode("NOIDA-SEC62-01").build();
        when(towerRepository.findByTowerCodeIgnoreCase("NOIDA-SEC62-01")).thenReturn(Optional.of(tower));

        var res = normalizer.resolve(" NOIDA-SEC62-01 ");

        assertThat(res.tower()).isNotNull();
        assertThat(res.matchStatus()).isEqualTo("MATCHED");
    }

    @Test
    void matchesFuzzyNormalizedTowerCode() {
        Tower tower = Tower.builder().id(1L).towerCode("NOIDA-SEC62-01").build();
        when(towerRepository.findByTowerCodeIgnoreCase("noida sec62 001")).thenReturn(Optional.empty());
        when(towerRepository.findByTowerCodeIgnoreCase("NOIDA-SEC62-01")).thenReturn(Optional.of(tower));

        var res = normalizer.resolve("noida sec62 001");

        assertThat(res.tower()).isNotNull();
        assertThat(res.matchStatus()).isEqualTo("MATCHED_FUZZY");
        assertThat(res.rawTowerCode()).isEqualTo("noida sec62 001");
    }

    @Test
    void returnsUnmatchedWhenUnknownTowerCode() {
        when(towerRepository.findByTowerCodeIgnoreCase("UNKNOWN-99")).thenReturn(Optional.empty());

        var res = normalizer.resolve("UNKNOWN-99");

        assertThat(res.tower()).isNull();
        assertThat(res.rawTowerCode()).isEqualTo("UNKNOWN-99");
        assertThat(res.matchStatus()).isEqualTo("UNMATCHED");
    }
}
