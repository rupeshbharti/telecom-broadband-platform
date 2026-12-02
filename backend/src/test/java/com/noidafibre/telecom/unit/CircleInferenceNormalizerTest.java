package com.noidafibre.telecom.unit;

import com.noidafibre.telecom.entity.Subscriber;
import com.noidafibre.telecom.entity.TelecomCircle;
import com.noidafibre.telecom.entity.Tower;
import com.noidafibre.telecom.importer.CircleInferenceNormalizer;
import com.noidafibre.telecom.repository.TelecomCircleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CircleInferenceNormalizerTest {

    @Mock
    private TelecomCircleRepository circleRepository;

    private CircleInferenceNormalizer normalizer;

    private TelecomCircle delCircle;
    private TelecomCircle upeCircle;
    private TelecomCircle unkCircle;

    @BeforeEach
    void setUp() {
        normalizer = new CircleInferenceNormalizer(circleRepository);
        delCircle = TelecomCircle.builder().id(1L).code("DEL").name("Delhi NCR").state("Delhi").build();
        upeCircle = TelecomCircle.builder().id(2L).code("UPE").name("UP East").state("UP").build();
        unkCircle = TelecomCircle.builder().id(5L).code("UNK").name("Unknown").state("Unspecified").build();
    }

    @Test
    void usesDirectCircleWhenValid() {
        when(circleRepository.findByCodeIgnoreCase("DEL")).thenReturn(Optional.of(delCircle));

        var res = normalizer.resolve("del", null, null);

        assertThat(res.circle().getCode()).isEqualTo("DEL");
        assertThat(res.inferred()).isFalse();
    }

    @Test
    void fallsBackToSubscriberHomeCircleWhenRawCircleMissing() {
        Subscriber sub = Subscriber.builder().id(1L).circle(upeCircle).build();

        var res = normalizer.resolve("  ", sub, null);

        assertThat(res.circle().getCode()).isEqualTo("UPE");
        assertThat(res.inferred()).isTrue();
    }

    @Test
    void fallsBackToTowerCircleWhenSubscriberHasNoCircle() {
        when(circleRepository.findByCodeIgnoreCase("INVALID")).thenReturn(Optional.empty());
        Tower tower = Tower.builder().id(10L).towerCode("DEL-CP-01").circle(delCircle).build();

        var res = normalizer.resolve("INVALID", null, tower);

        assertThat(res.circle().getCode()).isEqualTo("DEL");
        assertThat(res.inferred()).isTrue();
    }

    @Test
    void assignsSentinelUnkWhenAllFallbacksMissing() {
        when(circleRepository.findByCodeIgnoreCase("UNK")).thenReturn(Optional.of(unkCircle));

        var res = normalizer.resolve(null, null, null);

        assertThat(res.circle().getCode()).isEqualTo("UNK");
        assertThat(res.inferred()).isTrue();
    }
}
