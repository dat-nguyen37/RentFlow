import type { DocumentUrl } from '@/features/contracts/types/contract.types';
import type { PresignedPhotoUploadResponse } from '@/features/rooms/types/room.types';
import { axiosClient } from '@/shared/api/axiosClient';
import type { ApiResponse } from '@/shared/types/api.types';
import type {
  Invoice,
  InvoiceStatus,
  MeterReading,
  PaymentTransaction,
  RecordMeterReadingPayload,
  RecordPaymentPayload,
} from '@/features/billing/types/billing.types';

export const billingApi = {
  async listMeterReadings(params: {
    buildingId: string;
    billingMonth?: string;
    roomId?: string;
  }): Promise<MeterReading[]> {
    const response = await axiosClient.get<ApiResponse<MeterReading[]>>(
      '/api/v1/manage/meter-readings',
      { params },
    );
    return response.data.data;
  },

  async suggestPreviousIndex(params: {
    roomId: string;
    serviceConfigId: string;
    billingMonth: string;
  }): Promise<number> {
    const response = await axiosClient.get<ApiResponse<number>>(
      '/api/v1/manage/meter-readings/previous-index',
      { params },
    );
    return response.data.data;
  },

  async presignMeterPhoto(
    roomId: string,
    payload: { fileName: string; contentType: string },
  ): Promise<PresignedPhotoUploadResponse> {
    const response = await axiosClient.post<ApiResponse<PresignedPhotoUploadResponse>>(
      `/api/v1/manage/meter-readings/rooms/${roomId}/photo-presign`,
      payload,
    );
    return response.data.data;
  },

  async recordMeterReading(payload: RecordMeterReadingPayload): Promise<MeterReading> {
    const response = await axiosClient.post<ApiResponse<MeterReading>>(
      '/api/v1/manage/meter-readings',
      payload,
    );
    return response.data.data;
  },

  async listInvoices(params?: {
    buildingId?: string;
    billingMonth?: string;
    status?: InvoiceStatus;
  }): Promise<Invoice[]> {
    const response = await axiosClient.get<ApiResponse<Invoice[]>>('/api/v1/manage/invoices', {
      params,
    });
    return response.data.data;
  },

  async getInvoice(invoiceId: string): Promise<Invoice> {
    const response = await axiosClient.get<ApiResponse<Invoice>>(
      `/api/v1/manage/invoices/${invoiceId}`,
    );
    return response.data.data;
  },

  async generateBatchInvoices(payload: {
    buildingId: string;
    billingMonth: string;
  }): Promise<Invoice[]> {
    const response = await axiosClient.post<ApiResponse<Invoice[]>>(
      '/api/v1/manage/invoices/generate-batch',
      payload,
    );
    return response.data.data;
  },

  async addAdjustment(
    invoiceId: string,
    payload: { description: string; amount: number },
  ): Promise<Invoice> {
    const response = await axiosClient.post<ApiResponse<Invoice>>(
      `/api/v1/manage/invoices/${invoiceId}/adjustments`,
      payload,
    );
    return response.data.data;
  },

  async issueInvoice(invoiceId: string): Promise<Invoice> {
    const response = await axiosClient.post<ApiResponse<Invoice>>(
      `/api/v1/manage/invoices/${invoiceId}/issue`,
    );
    return response.data.data;
  },

  async issueBatchInvoices(buildingId: string, billingMonth: string): Promise<Invoice[]> {
    const response = await axiosClient.post<ApiResponse<Invoice[]>>(
      '/api/v1/manage/invoices/issue-batch',
      null,
      { params: { buildingId, billingMonth } },
    );
    return response.data.data;
  },

  async getInvoicePdfUrl(invoiceId: string): Promise<DocumentUrl> {
    const response = await axiosClient.get<ApiResponse<DocumentUrl>>(
      `/api/v1/manage/invoices/${invoiceId}/pdf`,
    );
    return response.data.data;
  },

  async listPayments(invoiceId: string): Promise<PaymentTransaction[]> {
    const response = await axiosClient.get<ApiResponse<PaymentTransaction[]>>(
      `/api/v1/manage/invoices/${invoiceId}/payments`,
    );
    return response.data.data;
  },

  async recordPayment(
    invoiceId: string,
    payload: RecordPaymentPayload,
  ): Promise<PaymentTransaction> {
    const response = await axiosClient.post<ApiResponse<PaymentTransaction>>(
      `/api/v1/manage/invoices/${invoiceId}/payments`,
      payload,
    );
    return response.data.data;
  },

  async simulateSepayPayment(invoiceId: string, amount?: number): Promise<{ message: string; status: string }> {
    const response = await axiosClient.post<ApiResponse<{ message: string; status: string }>>(
      `/api/v1/manage/invoices/${invoiceId}/payments/simulate-sepay`,
      null,
      { params: amount ? { amount } : undefined },
    );
    return response.data.data;
  },
};
