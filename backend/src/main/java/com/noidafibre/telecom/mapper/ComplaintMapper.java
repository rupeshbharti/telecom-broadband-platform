package com.noidafibre.telecom.mapper;

import com.noidafibre.telecom.dto.ComplaintDto;
import com.noidafibre.telecom.entity.Complaint;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface ComplaintMapper {

    @Mapping(target = "subscriberId", source = "subscriber.id")
    @Mapping(target = "subscriberName", source = "subscriber.fullName")
    @Mapping(target = "towerCode", source = "tower.towerCode")
    @Mapping(target = "parentComplaintId", source = "parentComplaint.id")
    @Mapping(target = "duplicateOf", source = "parentComplaint.id")
    @Mapping(target = "linkedDuplicates", ignore = true)
    ComplaintDto toDto(Complaint complaint);

    default ComplaintDto toDetailDto(Complaint complaint, List<Complaint> duplicates) {
        ComplaintDto base = toDto(complaint);
        List<ComplaintDto> dupDtos = duplicates == null ? List.of() : duplicates.stream().map(this::toDto).toList();
        return new ComplaintDto(
                base.id(),
                base.subscriberId(),
                base.subscriberName(),
                base.towerCode(),
                base.rawTowerCode(),
                base.category(),
                base.description(),
                base.status(),
                base.source(),
                base.dedupeKey(),
                base.parentComplaintId(),
                base.duplicateOf(),
                base.resolutionNote(),
                base.version(),
                base.createdAt(),
                base.updatedAt(),
                dupDtos
        );
    }
}
