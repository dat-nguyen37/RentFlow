package com.rentflow.module.building.repository;

import com.rentflow.module.building.domain.RoomAsset;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoomAssetRepository extends JpaRepository<RoomAsset, UUID> {

    List<RoomAsset> findByRoomIdOrderByCreatedAtAsc(UUID roomId);

    List<RoomAsset> findByRoomIdIn(Collection<UUID> roomIds);

    long countByRoomId(UUID roomId);
}
