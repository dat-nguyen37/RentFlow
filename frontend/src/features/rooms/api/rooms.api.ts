import { axiosClient } from '@/shared/api/axiosClient';
import type { ApiResponse } from '@/shared/types/api.types';
import type {
  PresignedPhotoUploadResponse,
  Room,
  RoomAsset,
  RoomAssetPayload,
  RoomListingPayload,
  RoomPayload,
  RoomStatus,
} from '@/features/rooms/types/room.types';

export const roomsApi = {
  async listByBuilding(
    buildingId: string,
    params?: { status?: RoomStatus; floor?: number },
  ): Promise<Room[]> {
    const response = await axiosClient.get<ApiResponse<Room[]>>(
      `/api/v1/manage/buildings/${buildingId}/rooms`,
      { params },
    );
    return response.data.data;
  },

  async getById(roomId: string): Promise<Room> {
    const response = await axiosClient.get<ApiResponse<Room>>(`/api/v1/manage/rooms/${roomId}`);
    return response.data.data;
  },

  async create(buildingId: string, payload: RoomPayload): Promise<Room> {
    const response = await axiosClient.post<ApiResponse<Room>>(
      `/api/v1/manage/buildings/${buildingId}/rooms`,
      payload,
    );
    return response.data.data;
  },

  async update(roomId: string, payload: RoomPayload): Promise<Room> {
    const response = await axiosClient.put<ApiResponse<Room>>(
      `/api/v1/manage/rooms/${roomId}`,
      payload,
    );
    return response.data.data;
  },

  async updateListing(roomId: string, payload: RoomListingPayload): Promise<Room> {
    const response = await axiosClient.patch<ApiResponse<Room>>(
      `/api/v1/manage/rooms/${roomId}/listing`,
      payload,
    );
    return response.data.data;
  },

  async createPresignedPhotoUpload(
    roomId: string,
    payload: { fileName: string; contentType: string },
  ): Promise<PresignedPhotoUploadResponse> {
    const response = await axiosClient.post<ApiResponse<PresignedPhotoUploadResponse>>(
      `/api/v1/manage/rooms/${roomId}/photos/presign`,
      payload,
    );
    return response.data.data;
  },

  async updatePhotos(roomId: string, photos: string[]): Promise<Room> {
    const response = await axiosClient.put<ApiResponse<Room>>(
      `/api/v1/manage/rooms/${roomId}/photos`,
      { photos },
    );
    return response.data.data;
  },

  async remove(roomId: string): Promise<void> {
    await axiosClient.delete(`/api/v1/manage/rooms/${roomId}`);
  },

  async listAssets(roomId: string): Promise<RoomAsset[]> {
    const response = await axiosClient.get<ApiResponse<RoomAsset[]>>(
      `/api/v1/manage/rooms/${roomId}/assets`,
    );
    return response.data.data;
  },

  async createAsset(roomId: string, payload: RoomAssetPayload): Promise<RoomAsset> {
    const response = await axiosClient.post<ApiResponse<RoomAsset>>(
      `/api/v1/manage/rooms/${roomId}/assets`,
      payload,
    );
    return response.data.data;
  },

  async updateAsset(roomId: string, assetId: string, payload: RoomAssetPayload): Promise<RoomAsset> {
    const response = await axiosClient.put<ApiResponse<RoomAsset>>(
      `/api/v1/manage/rooms/${roomId}/assets/${assetId}`,
      payload,
    );
    return response.data.data;
  },

  async deleteAsset(roomId: string, assetId: string): Promise<void> {
    await axiosClient.delete(`/api/v1/manage/rooms/${roomId}/assets/${assetId}`);
  },
};
