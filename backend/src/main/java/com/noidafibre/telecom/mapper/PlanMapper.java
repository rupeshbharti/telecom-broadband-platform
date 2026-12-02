package com.noidafibre.telecom.mapper;

import com.noidafibre.telecom.dto.PlanDto;
import com.noidafibre.telecom.entity.Plan;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.math.BigDecimal;

@Mapper(componentModel = "spring")
public interface PlanMapper {

    @Mapping(target = "effectivePrice", source = "price")
    PlanDto toDto(Plan plan);

    default PlanDto toDtoWithEffectivePrice(Plan plan, BigDecimal effectivePrice) {
        return new PlanDto(
                plan.getId(),
                plan.getCode(),
                plan.getName(),
                plan.getPrice(),
                effectivePrice != null ? effectivePrice : plan.getPrice(),
                plan.getValidityDays(),
                plan.getDataQuotaGb(),
                plan.getSpeedMbps(),
                plan.getFupSpeedMbps(),
                plan.getOttBenefits(),
                plan.getActive(),
                plan.getVersion(),
                plan.getCreatedAt()
        );
    }
}
