package com.noidafibre.telecom.mapper;

import com.noidafibre.telecom.dto.SubscriberDto;
import com.noidafibre.telecom.entity.PlanChange;
import com.noidafibre.telecom.entity.Subscriber;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface SubscriberMapper {

    @Mapping(target = "circleCode", source = "circle.code")
    @Mapping(target = "circleName", source = "circle.name")
    @Mapping(target = "activePlanId", source = "activePlan.id")
    @Mapping(target = "activePlanName", source = "activePlan.name")
    SubscriberDto toDto(Subscriber subscriber);

    @Mapping(target = "fromPlanId", source = "fromPlan.id")
    @Mapping(target = "fromPlanName", source = "fromPlan.name")
    @Mapping(target = "toPlanId", source = "toPlan.id")
    @Mapping(target = "toPlanName", source = "toPlan.name")
    SubscriberDto.PlanChangeDto toPlanChangeDto(PlanChange planChange);
}
