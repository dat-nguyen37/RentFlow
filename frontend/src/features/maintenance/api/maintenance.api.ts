import { axiosClient } from '@/shared/api/axiosClient';
import type { ApiResponse } from '@/shared/types/api.types';
import type {
  CreateMaintenanceTicketPayload,
  MaintenancePriority,
  MaintenanceStatus,
  MaintenanceTicket,
  UpdateMaintenanceTicketPayload,
} from '@/features/maintenance/types/maintenance.types';

export const maintenanceApi = {
  async listManage(params?: {
    buildingId?: string;
    status?: MaintenanceStatus;
    priority?: MaintenancePriority;
  }): Promise<MaintenanceTicket[]> {
    const response = await axiosClient.get<ApiResponse<MaintenanceTicket[]>>(
      '/api/v1/manage/maintenance',
      { params },
    );
    return response.data.data;
  },

  async updateManage(
    ticketId: string,
    payload: UpdateMaintenanceTicketPayload,
  ): Promise<MaintenanceTicket> {
    const response = await axiosClient.patch<ApiResponse<MaintenanceTicket>>(
      `/api/v1/manage/maintenance/${ticketId}`,
      payload,
    );
    return response.data.data;
  },

  async listTenant(): Promise<MaintenanceTicket[]> {
    const response = await axiosClient.get<ApiResponse<MaintenanceTicket[]>>(
      '/api/v1/tenant/maintenance',
    );
    return response.data.data;
  },

  async createTenant(payload: CreateMaintenanceTicketPayload): Promise<MaintenanceTicket> {
    const response = await axiosClient.post<ApiResponse<MaintenanceTicket>>(
      '/api/v1/tenant/maintenance',
      payload,
    );
    return response.data.data;
  },
};
