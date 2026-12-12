import type { Invoice, MeterReading } from '@/features/billing/types/billing.types';
import type { DocumentUrl } from '@/features/contracts/types/contract.types';
import { axiosClient } from '@/shared/api/axiosClient';
import type { ApiResponse } from '@/shared/types/api.types';

export interface InAppNotification {
  id: string;
  type: string;
  title: string;
  content: string;
  referenceType: string | null;
  referenceId: string | null;
  isRead: boolean;
  readAt: string | null;
  createdAt: string;
}

export const tenantPortalApi = {
  async listMyInvoices(): Promise<Invoice[]> {
    const response = await axiosClient.get<ApiResponse<Invoice[]>>('/api/v1/tenant/invoices');
    return response.data.data;
  },

  async getMyInvoicePdfUrl(invoiceId: string): Promise<DocumentUrl> {
    const response = await axiosClient.get<ApiResponse<DocumentUrl>>(
      `/api/v1/tenant/invoices/${invoiceId}/pdf`,
    );
    return response.data.data;
  },

  async listMyMeterReadings(billingMonth?: string): Promise<MeterReading[]> {
    const response = await axiosClient.get<ApiResponse<MeterReading[]>>(
      '/api/v1/tenant/meter-readings',
      { params: billingMonth ? { billingMonth } : undefined },
    );
    return response.data.data;
  },

  async listMyNotifications(): Promise<InAppNotification[]> {
    const response = await axiosClient.get<ApiResponse<InAppNotification[]>>('/api/v1/notifications');
    return response.data.data;
  },

  async markNotificationRead(notificationId: string): Promise<InAppNotification> {
    const response = await axiosClient.patch<ApiResponse<InAppNotification>>(
      `/api/v1/notifications/${notificationId}/read`,
    );
    return response.data.data;
  },
};
