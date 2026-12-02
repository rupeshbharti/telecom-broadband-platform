package com.noidafibre.telecom.mapper;

import com.noidafibre.telecom.dto.RechargeDto;
import com.noidafibre.telecom.entity.Recharge;
import com.noidafibre.telecom.entity.UsageRecord;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface RechargeMapper {

    @Mapping(target = "subscriberId", source = "subscriber.id")
    @Mapping(target = "subscriberAccount", source = "subscriber.accountNumber")
    @Mapping(target = "planId", source = "plan.id")
    @Mapping(target = "planName", source = "plan.name")
    @Mapping(target = "circleCode", source = "circle.code")
    RechargeDto toDto(Recharge recharge);

    @Mapping(target = "subscriberId", source = "subscriber.id")
    @Mapping(target = "towerCode", source = "tower.towerCode")
    RechargeDto.UsageRecordDto toUsageDto(UsageRecord record);
}
