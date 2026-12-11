import { axiosClient } from '@/shared/api/axiosClient';
import type { ApiResponse } from '@/shared/types/api.types';
import type {
  AssignStaffPayload,
  Building,
  BuildingPayload,
  BuildingStaff,
  ServiceConfig,
  ServiceConfigPayload,
} from '@/features/buildings/types/building.types';

export const buildingsApi = {
  async list(): Promise<Building[]> {
    const response = await axiosClient.get<ApiResponse<Building[]>>('/api/v1/manage/buildings');
    return response.data.data;
  },

  async getById(buildingId: string): Promise<Building> {
    const response = await axiosClient.get<ApiResponse<Building>>(`/api/v1/manage/buildings/${buildingId}`);
    return response.data.data;
  },

  async create(payload: BuildingPayload): Promise<Building> {
    const response = await axiosClient.post<ApiResponse<Building>>('/api/v1/manage/buildings', payload);
    return response.data.data;
  },

  async update(buildingId: string, payload: BuildingPayload): Promise<Building> {
    const response = await axiosClient.put<ApiResponse<Building>>(
      `/api/v1/manage/buildings/${buildingId}`,
      payload,
    );
    return response.data.data;
  },

  async remove(buildingId: string): Promise<void> {
    await axiosClient.delete(`/api/v1/manage/buildings/${buildingId}`);
  },

  async listStaff(buildingId: string): Promise<BuildingStaff[]> {
    const response = await axiosClient.get<ApiResponse<BuildingStaff[]>>(
      `/api/v1/manage/buildings/${buildingId}/staff`,
    );
    return response.data.data;
  },

  async assignStaff(buildingId: string, payload: AssignStaffPayload): Promise<BuildingStaff> {
    const response = await axiosClient.post<ApiResponse<BuildingStaff>>(
      `/api/v1/manage/buildings/${buildingId}/staff`,
      payload,
    );
    return response.data.data;
  },

  async removeStaff(buildingId: string, staffId: string): Promise<void> {
    await axiosClient.delete(`/api/v1/manage/buildings/${buildingId}/staff/${staffId}`);
  },

  async listServices(buildingId: string): Promise<ServiceConfig[]> {
    const response = await axiosClient.get<ApiResponse<ServiceConfig[]>>(
      `/api/v1/manage/buildings/${buildingId}/services`,
    );
    return response.data.data;
  },

  async createService(buildingId: string, payload: ServiceConfigPayload): Promise<ServiceConfig> {
    const response = await axiosClient.post<ApiResponse<ServiceConfig>>(
      `/api/v1/manage/buildings/${buildingId}/services`,
      payload,
    );
    return response.data.data;
  },

  async updateService(
    buildingId: string,
    serviceId: string,
    payload: ServiceConfigPayload,
  ): Promise<ServiceConfig> {
    const response = await axiosClient.put<ApiResponse<ServiceConfig>>(
      `/api/v1/manage/buildings/${buildingId}/services/${serviceId}`,
      payload,
    );
    return response.data.data;
  },

  async deleteService(buildingId: string, serviceId: string): Promise<void> {
    await axiosClient.delete(`/api/v1/manage/buildings/${buildingId}/services/${serviceId}`);
  },
};
