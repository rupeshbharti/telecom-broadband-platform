package com.noidafibre.telecom.mapper;

import com.noidafibre.telecom.dto.CircleDto;
import com.noidafibre.telecom.entity.TelecomCircle;
import com.noidafibre.telecom.entity.Tower;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface CircleMapper {
    CircleDto toDto(TelecomCircle circle);

    @Mapping(target = "circleCode", source = "circle.code")
    CircleDto.TowerDto toTowerDto(Tower tower);
}
