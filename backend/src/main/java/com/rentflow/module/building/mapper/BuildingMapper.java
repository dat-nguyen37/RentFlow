package com.rentflow.module.building.mapper;

import com.rentflow.module.building.domain.RoomAsset;
import com.rentflow.module.building.domain.ServiceConfig;
import com.rentflow.module.building.dto.RoomAssetResponse;
import com.rentflow.module.building.dto.ServiceConfigResponse;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface BuildingMapper {

    RoomAssetResponse toRoomAssetResponse(RoomAsset asset);

    ServiceConfigResponse toServiceConfigResponse(ServiceConfig config);
}
