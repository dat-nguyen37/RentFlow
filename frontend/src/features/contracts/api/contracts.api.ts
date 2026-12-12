import type { PresignedPhotoUploadResponse } from '@/features/rooms/types/room.types';
import { axiosClient } from '@/shared/api/axiosClient';
import type { ApiResponse } from '@/shared/types/api.types';
import type {
  Contract,
  ContractMember,
  ContractMemberPayload,
  ContractStatus,
  CreateContractPayload,
  DocumentUrl,
  SignContractPayload,
  TerminateContractPayload,
  TerminationSettlementPreview,
} from '@/features/contracts/types/contract.types';

export const contractsApi = {
  async listManage(params?: { buildingId?: string; status?: ContractStatus }): Promise<Contract[]> {
    const response = await axiosClient.get<ApiResponse<Contract[]>>('/api/v1/manage/contracts', { params });
    return response.data.data;
  },

  async getManage(contractId: string): Promise<Contract> {
    const response = await axiosClient.get<ApiResponse<Contract>>(`/api/v1/manage/contracts/${contractId}`);
    return response.data.data;
  },

  async create(payload: CreateContractPayload): Promise<Contract> {
    const response = await axiosClient.post<ApiResponse<Contract>>('/api/v1/manage/contracts', payload);
    return response.data.data;
  },

  async signAsManage(contractId: string, payload: SignContractPayload): Promise<Contract> {
    const response = await axiosClient.post<ApiResponse<Contract>>(
      `/api/v1/manage/contracts/${contractId}/sign`,
      payload,
    );
    return response.data.data;
  },

  async getManagePdfUrl(contractId: string, type: 'CONTRACT' | 'TERMINATION' = 'CONTRACT'): Promise<DocumentUrl> {
    const response = await axiosClient.get<ApiResponse<DocumentUrl>>(
      `/api/v1/manage/contracts/${contractId}/pdf`,
      { params: { type } },
    );
    return response.data.data;
  },

  async listMembers(contractId: string): Promise<ContractMember[]> {
    const response = await axiosClient.get<ApiResponse<ContractMember[]>>(
      `/api/v1/manage/contracts/${contractId}/members`,
    );
    return response.data.data;
  },

  async addMember(contractId: string, payload: ContractMemberPayload): Promise<ContractMember> {
    const response = await axiosClient.post<ApiResponse<ContractMember>>(
      `/api/v1/manage/contracts/${contractId}/members`,
      payload,
    );
    return response.data.data;
  },

  async updateMember(
    contractId: string,
    memberId: string,
    payload: ContractMemberPayload,
  ): Promise<ContractMember> {
    const response = await axiosClient.put<ApiResponse<ContractMember>>(
      `/api/v1/manage/contracts/${contractId}/members/${memberId}`,
      payload,
    );
    return response.data.data;
  },

  async removeMember(contractId: string, memberId: string): Promise<void> {
    await axiosClient.delete(`/api/v1/manage/contracts/${contractId}/members/${memberId}`);
  },

  async presignIdCardUpload(
    contractId: string,
    memberId: string,
    side: 'front' | 'back',
    payload: { fileName: string; contentType: string },
  ): Promise<PresignedPhotoUploadResponse> {
    const response = await axiosClient.post<ApiResponse<PresignedPhotoUploadResponse>>(
      `/api/v1/manage/contracts/${contractId}/members/${memberId}/id-card/presign`,
      payload,
      { params: { side } },
    );
    return response.data.data;
  },

  async previewTermination(
    contractId: string,
    payload: TerminateContractPayload,
  ): Promise<TerminationSettlementPreview> {
    const response = await axiosClient.post<ApiResponse<TerminationSettlementPreview>>(
      `/api/v1/manage/contracts/${contractId}/termination-preview`,
      payload,
    );
    return response.data.data;
  },

  async terminate(contractId: string, payload: TerminateContractPayload): Promise<Contract> {
    const response = await axiosClient.post<ApiResponse<Contract>>(
      `/api/v1/manage/contracts/${contractId}/terminate`,
      payload,
    );
    return response.data.data;
  },

  // Tenant Portal APIs
  async listTenant(): Promise<Contract[]> {
    const response = await axiosClient.get<ApiResponse<Contract[]>>('/api/v1/tenant/contracts');
    return response.data.data;
  },

  async signAsTenant(contractId: string, signatureBase64: string): Promise<Contract> {
    const response = await axiosClient.post<ApiResponse<Contract>>(
      `/api/v1/tenant/contracts/${contractId}/sign`,
      { signatureBase64 },
    );
    return response.data.data;
  },

  async getTenantPdfUrl(contractId: string, type: 'CONTRACT' | 'TERMINATION' = 'CONTRACT'): Promise<DocumentUrl> {
    const response = await axiosClient.get<ApiResponse<DocumentUrl>>(
      `/api/v1/tenant/contracts/${contractId}/pdf`,
      { params: { type } },
    );
    return response.data.data;
  },
};
