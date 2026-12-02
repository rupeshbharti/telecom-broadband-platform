package com.noidafibre.telecom.unit;

import com.noidafibre.telecom.dto.PlanDto;
import com.noidafibre.telecom.entity.Plan;
import com.noidafibre.telecom.entity.PlanCircle;
import com.noidafibre.telecom.entity.TelecomCircle;
import com.noidafibre.telecom.exception.BusinessValidationException;
import com.noidafibre.telecom.mapper.PlanMapper;
import com.noidafibre.telecom.repository.PlanCircleRepository;
import com.noidafibre.telecom.repository.PlanRepository;
import com.noidafibre.telecom.repository.RechargeRepository;
import com.noidafibre.telecom.service.AuditService;
import com.noidafibre.telecom.service.PlanService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PlanServiceTest {

    @Mock
    private PlanRepository planRepository;
    @Mock
    private PlanCircleRepository planCircleRepository;
    @Mock
    private RechargeRepository rechargeRepository;
    @Mock
    private AuditService auditService;

    private PlanService planService;

    @BeforeEach
    void setUp() {
        PlanMapper mapper = Mappers.getMapper(PlanMapper.class);
        planService = new PlanService(planRepository, planCircleRepository, rechargeRepository, mapper, auditService);
    }

    @Test
    void comparesPlansWithCircleOverrideAndCalculatesMetrics() {
        Plan p1 = Plan.builder()
                .id(1L).code("FIBRE-100M").name("Starter 100M")
                .price(new BigDecimal("499.00")).validityDays(30)
                .dataQuotaGb(new BigDecimal("1000.00")).speedMbps(100).fupSpeedMbps(2).build();
        Plan p2 = Plan.builder()
                .id(2L).code("FIBRE-200M").name("Ultra 200M")
                .price(new BigDecimal("799.00")).validityDays(30)
                .dataQuotaGb(new BigDecimal("2000.00")).speedMbps(200).fupSpeedMbps(5).build();

        TelecomCircle upe = TelecomCircle.builder().id(2L).code("UPE").build();
        PlanCircle override = PlanCircle.builder().plan(p1).circle(upe).priceOverride(new BigDecimal("450.00")).build();

        when(planRepository.findByIdIn(List.of(1L, 2L))).thenReturn(List.of(p1, p2));
        when(planCircleRepository.findByCircleCodeAndPlanIdIn("UPE", List.of(1L, 2L))).thenReturn(List.of(override));

        PlanDto.ComparisonResponse res = planService.comparePlans(List.of(1L, 2L), "UPE");

        assertThat(res.circleCode()).isEqualTo("UPE");
        assertThat(res.plans()).hasSize(2);
        assertThat(res.plans().get(0).effectivePrice()).isEqualByComparingTo("450.00");
        assertThat(res.plans().get(0).costPerDay()).isEqualByComparingTo("15.00");
        assertThat(res.plans().get(1).effectivePrice()).isEqualByComparingTo("799.00");
    }

    @Test
    void rejectsComparisonWithFewerThanTwoPlans() {
        assertThatThrownBy(() -> planService.comparePlans(List.of(1L), "UPE"))
                .isInstanceOf(BusinessValidationException.class);
    }
}
