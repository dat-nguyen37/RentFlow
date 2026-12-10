export type UserRole = 'OWNER' | 'MANAGER' | 'TENANT';
export type UserStatus = 'ACTIVE' | 'INACTIVE' | 'LOCKED';

export interface UserProfile {
  id: string;
  fullName: string;
  email: string;
  phone: string;
  role: UserRole;
  status: UserStatus;
  avatarUrl?: string | null;
  identityNumber?: string | null;
  address?: string | null;
  createdAt: string;
}

export interface AuthResponseData {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  expiresIn: number;
  user: UserProfile;
}

export interface LoginPayload {
  identifier: string;
  password: string;
}

export interface RegisterOwnerPayload {
  fullName: string;
  email: string;
  phone: string;
  password: string;
}
