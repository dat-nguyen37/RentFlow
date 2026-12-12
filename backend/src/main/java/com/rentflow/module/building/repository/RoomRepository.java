package com.rentflow.module.building.repository;

import com.rentflow.module.building.domain.Room;
import com.rentflow.module.building.domain.RoomStatus;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoomRepository extends JpaRepository<Room, UUID> {

    List<Room> findByBuildingIdOrderByFloorAscRoomNumberAsc(UUID buildingId);

    List<Room> findByBuildingIdIn(Collection<UUID> buildingIds);

    boolean existsByBuildingIdAndRoomNumberIgnoreCase(UUID buildingId, String roomNumber);

    boolean existsByBuildingIdAndRoomNumberIgnoreCaseAndIdNot(UUID buildingId, String roomNumber, UUID excludeId);

    long countByBuildingIdAndStatus(UUID buildingId, RoomStatus status);

    List<Room> findByIsListedTrueAndStatusInOrderByUpdatedAtDesc(Collection<RoomStatus> statuses);
}
