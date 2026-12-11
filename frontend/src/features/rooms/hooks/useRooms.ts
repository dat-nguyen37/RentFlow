import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { BUILDING_QUERY_KEYS } from '@/features/buildings/hooks/useBuildings';
import { roomsApi } from '@/features/rooms/api/rooms.api';
import type {
  RoomAssetPayload,
  RoomListingPayload,
  RoomPayload,
  RoomStatus,
} from '@/features/rooms/types/room.types';

export const ROOM_QUERY_KEYS = {
  byBuilding: (buildingId: string, status?: RoomStatus, floor?: number) =>
    ['rooms', 'building', buildingId, { status: status ?? null, floor: floor ?? null }] as const,
  buildingAll: (buildingId: string) => ['rooms', 'building', buildingId] as const,
  detail: (roomId: string) => ['rooms', roomId] as const,
  assets: (roomId: string) => ['rooms', roomId, 'assets'] as const,
};

export function useBuildingRoomsQuery(
  buildingId: string | null,
  filters?: { status?: RoomStatus; floor?: number },
) {
  return useQuery({
    queryKey: ROOM_QUERY_KEYS.byBuilding(buildingId ?? '', filters?.status, filters?.floor),
    queryFn: () => roomsApi.listByBuilding(buildingId!, filters),
    enabled: Boolean(buildingId),
  });
}

export function useRoomDetailQuery(roomId: string | null) {
  return useQuery({
    queryKey: ROOM_QUERY_KEYS.detail(roomId ?? ''),
    queryFn: () => roomsApi.getById(roomId!),
    enabled: Boolean(roomId),
  });
}

export function useCreateRoomMutation(buildingId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload: RoomPayload) => roomsApi.create(buildingId, payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ROOM_QUERY_KEYS.buildingAll(buildingId) });
      queryClient.invalidateQueries({ queryKey: BUILDING_QUERY_KEYS.all });
    },
  });
}

export function useUpdateRoomMutation(buildingId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ roomId, payload }: { roomId: string; payload: RoomPayload }) =>
      roomsApi.update(roomId, payload),
    onSuccess: (updated) => {
      queryClient.invalidateQueries({ queryKey: ROOM_QUERY_KEYS.buildingAll(buildingId) });
      queryClient.invalidateQueries({ queryKey: ROOM_QUERY_KEYS.detail(updated.id) });
      queryClient.invalidateQueries({ queryKey: BUILDING_QUERY_KEYS.all });
    },
  });
}

export function useUpdateRoomListingMutation(buildingId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ roomId, payload }: { roomId: string; payload: RoomListingPayload }) =>
      roomsApi.updateListing(roomId, payload),
    onSuccess: (updated) => {
      queryClient.invalidateQueries({ queryKey: ROOM_QUERY_KEYS.buildingAll(buildingId) });
      queryClient.invalidateQueries({ queryKey: ROOM_QUERY_KEYS.detail(updated.id) });
    },
  });
}

export function useUpdateRoomPhotosMutation(buildingId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ roomId, photos }: { roomId: string; photos: string[] }) =>
      roomsApi.updatePhotos(roomId, photos),
    onSuccess: (updated) => {
      queryClient.invalidateQueries({ queryKey: ROOM_QUERY_KEYS.buildingAll(buildingId) });
      queryClient.invalidateQueries({ queryKey: ROOM_QUERY_KEYS.detail(updated.id) });
    },
  });
}

export function useDeleteRoomMutation(buildingId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (roomId: string) => roomsApi.remove(roomId),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ROOM_QUERY_KEYS.buildingAll(buildingId) });
      queryClient.invalidateQueries({ queryKey: BUILDING_QUERY_KEYS.all });
    },
  });
}

export function useRoomAssetsQuery(roomId: string | null) {
  return useQuery({
    queryKey: ROOM_QUERY_KEYS.assets(roomId ?? ''),
    queryFn: () => roomsApi.listAssets(roomId!),
    enabled: Boolean(roomId),
  });
}

export function useCreateRoomAssetMutation(roomId: string, buildingId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload: RoomAssetPayload) => roomsApi.createAsset(roomId, payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ROOM_QUERY_KEYS.assets(roomId) });
      queryClient.invalidateQueries({ queryKey: ROOM_QUERY_KEYS.detail(roomId) });
      queryClient.invalidateQueries({ queryKey: ROOM_QUERY_KEYS.buildingAll(buildingId) });
    },
  });
}

export function useUpdateRoomAssetMutation(roomId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ assetId, payload }: { assetId: string; payload: RoomAssetPayload }) =>
      roomsApi.updateAsset(roomId, assetId, payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ROOM_QUERY_KEYS.assets(roomId) });
    },
  });
}

export function useDeleteRoomAssetMutation(roomId: string, buildingId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (assetId: string) => roomsApi.deleteAsset(roomId, assetId),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ROOM_QUERY_KEYS.assets(roomId) });
      queryClient.invalidateQueries({ queryKey: ROOM_QUERY_KEYS.detail(roomId) });
      queryClient.invalidateQueries({ queryKey: ROOM_QUERY_KEYS.buildingAll(buildingId) });
    },
  });
}
