import { axiosClient } from '@/shared/api/axiosClient';
import type { ApiResponse } from '@/shared/types/api.types';
import type {
  AuthResponseData,
  LoginPayload,
  RegisterOwnerPayload,
  UserProfile,
} from '@/features/auth/types/auth.types';

export const authApi = {
  async login(payload: LoginPayload): Promise<AuthResponseData> {
    const response = await axiosClient.post<ApiResponse<AuthResponseData>>('/api/v1/auth/login', payload);
    return response.data.data;
  },

  async registerOwner(payload: RegisterOwnerPayload): Promise<AuthResponseData> {
    const response = await axiosClient.post<ApiResponse<AuthResponseData>>(
      '/api/v1/auth/register-owner',
      payload,
    );
    return response.data.data;
  },

  async logout(refreshToken: string): Promise<void> {
    await axiosClient.post('/api/v1/auth/logout', { refreshToken });
  },

  async getCurrentUser(): Promise<UserProfile> {
    const response = await axiosClient.get<ApiResponse<UserProfile>>('/api/v1/auth/me');
    return response.data.data;
  },
};
