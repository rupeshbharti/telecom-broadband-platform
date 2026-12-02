package com.noidafibre.telecom.unit;

import com.noidafibre.telecom.dto.RechargeDto;
import com.noidafibre.telecom.entity.*;
import com.noidafibre.telecom.importer.CircleInferenceNormalizer;
import com.noidafibre.telecom.mapper.RechargeMapper;
import com.noidafibre.telecom.repository.PlanChangeRepository;
import com.noidafibre.telecom.repository.PlanCircleRepository;
import com.noidafibre.telecom.repository.RechargeRepository;
import com.noidafibre.telecom.service.AuditService;
import com.noidafibre.telecom.service.PlanService;
import com.noidafibre.telecom.service.RechargeService;
import com.noidafibre.telecom.service.SubscriberService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RechargeServiceTest {

    @Mock
    private RechargeRepository rechargeRepository;
    @Mock
    private PlanCircleRepository planCircleRepository;
    @Mock
    private PlanChangeRepository planChangeRepository;
    @Mock
    private SubscriberService subscriberService;
    @Mock
    private PlanService planService;
    @Mock
    private CircleInferenceNormalizer circleNormalizer;
    @Mock
    private AuditService auditService;

    private RechargeService rechargeService;

    @BeforeEach
    void setUp() {
        RechargeMapper mapper = Mappers.getMapper(RechargeMapper.class);
        rechargeService = new RechargeService(
                rechargeRepository, planCircleRepository, planChangeRepository,
                subscriberService, planService, circleNormalizer, mapper, auditService);
    }

    @Test
    void returnsExistingRechargeWhenIdempotencyKeyMatches() {
        Subscriber sub = Subscriber.builder().id(1L).accountNumber("SUB-10001").build();
        Plan plan = Plan.builder().id(2L).name("Ultra 200M").build();
        TelecomCircle circle = TelecomCircle.builder().id(1L).code("UPE").build();
        Recharge existing = Recharge.builder()
                .id(99L).subscriber(sub).plan(plan).circle(circle)
                .amount(new BigDecimal("799.00")).status("SUCCESS").paymentRef("PAY-ABC123").build();

        when(rechargeRepository.findByIdempotencyKeyAndCreatedAtAfter(eq("idem-123"), any()))
                .thenReturn(Optional.of(existing));

        RechargeDto dto = rechargeService.initiateRecharge(
                new RechargeDto.CreateRequest(1L, 2L, "UPE", false), "idem-123", "user");

        assertThat(dto.id()).isEqualTo(99L);
        assertThat(dto.paymentRef()).isEqualTo("PAY-ABC123");
        verify(rechargeRepository, never()).save(any());
    }

    @Test
    void processesNewRechargeAndRecordsPlanChange() {
        TelecomCircle upe = TelecomCircle.builder().id(2L).code("UPE").build();
        Plan oldPlan = Plan.builder().id(1L).code("OLD").name("Starter").price(new BigDecimal("499.00")).active(true).build();
        Plan newPlan = Plan.builder().id(2L).code("NEW").name("Ultra").price(new BigDecimal("799.00")).active(true).build();
        Subscriber sub = Subscriber.builder().id(1L).accountNumber("SUB-1").circle(upe).activePlan(oldPlan).build();

        when(rechargeRepository.findByIdempotencyKeyAndCreatedAtAfter(eq("idem-new"), any()))
                .thenReturn(Optional.empty());
        when(subscriberService.findActiveByIdOrThrow(1L)).thenReturn(sub);
        when(planService.findByIdOrThrow(2L)).thenReturn(newPlan);
        when(circleNormalizer.resolve(null, sub, null))
                .thenReturn(new CircleInferenceNormalizer.CircleResolution(upe, true));
        when(planCircleRepository.findByCircleIdAndPlanId(2L, 2L)).thenReturn(Optional.empty());
        when(rechargeRepository.save(any(Recharge.class))).thenAnswer(inv -> {
            Recharge r = inv.getArgument(0);
            r.setId(101L);
            return r;
        });

        RechargeDto dto = rechargeService.initiateRecharge(
                new RechargeDto.CreateRequest(1L, 2L, null, false), "idem-new", "user");

        assertThat(dto.id()).isEqualTo(101L);
        assertThat(dto.circleInferred()).isTrue();
        assertThat(dto.amount()).isEqualByComparingTo("799.00");
        assertThat(sub.getActivePlan()).isEqualTo(newPlan);
        verify(planChangeRepository).save(any(PlanChange.class));
    }
}
