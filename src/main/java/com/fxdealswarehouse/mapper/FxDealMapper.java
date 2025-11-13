package com.fxdealswarehouse.mapper;

import com.fxdealswarehouse.dto.FxDealRequest;
import com.fxdealswarehouse.model.FxDeal;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface FxDealMapper {

    @Mapping(target = "id", ignore = true) // We don't map the ID for creation
    FxDeal toEntity(FxDealRequest request);
}