import type { AssetCondition } from '@/features/rooms/types/room.types';

export type ContractStatus =
  | 'DRAFT'
  | 'PENDING_SIGNATURES'
  | 'ACTIVE'
  | 'EXPIRED'
  | 'TERMINATED'
  | 'CANCELLED';

export interface Contract {
  id: string;
  contractCode: string;
  buildingId: string;
  buildingName: string;
  buildingCode: string;
  buildingAddress: string;
  roomId: string;
  roomNumber: string;
  roomAreaSqm: number;
  bookingId: string | null;
  tenantUserId: string;
  tenantFullName: string;
  tenantPhone: string;
  tenantEmail: string;
  landlordUserId: string;
  landlordFullName: string;
  landlordPhone: string;
  landlordEmail: string;
  status: ContractStatus;
  startDate: string;
  endDate: string;
  monthlyRent: number;
  depositAmount: number;
  holdDepositDeducted: number;
  depositRemainingDue: number;
  paymentDay: number;
  termsNotes: string | null;
  landlordSigned: boolean;
  landlordSignedAt: string | null;
  landlordSignedIp: string | null;
  tenantSigned: boolean;
  tenantSignedAt: string | null;
  tenantSignedIp: string | null;
  hasContractPdf: boolean;
  terminatedAt: string | null;
  terminationReason: string | null;
  assetDamageDeduction: number;
  finalUtilityDeduction: number;
  depositRefundAmount: number;
  hasTerminationPdf: boolean;
  activeMemberCount: number;
  createdAt: string;
  updatedAt: string;
}

export interface CreateContractPayload {
  roomId: string;
  bookingId?: string;
  tenantFullName: string;
  tenantPhone: string;
  tenantEmail: string;
  tenantIdentityNumber?: string;
  tenantInitialPassword?: string;
  startDate: string;
  endDate: string;
  monthlyRent: number;
  depositAmount: number;
  paymentDay: number;
  termsNotes?: string;
}

export interface ContractMember {
  id: string;
  contractId: string;
  fullName: string;
  phone: string | null;
  identityNumber: string | null;
  dateOfBirth: string | null;
  isPrimaryTenant: boolean;
  idCardFrontKey: string | null;
  idCardFrontUrl: string | null;
  idCardBackKey: string | null;
  idCardBackUrl: string | null;
  moveInDate: string;
  moveOutDate: string | null;
  isActive: boolean;
  createdAt: string;
}

export interface ContractMemberPayload {
  fullName: string;
  phone?: string;
  identityNumber?: string;
  dateOfBirth?: string;
  isPrimaryTenant?: boolean;
  idCardFrontKey?: string;
  idCardBackKey?: string;
  moveInDate: string;
  moveOutDate?: string;
  isActive?: boolean;
}

export interface SignContractPayload {
  signatureBase64: string;
  signerSide?: 'LANDLORD' | 'TENANT';
}

export interface FinalUtilityItemPayload {
  name: string;
  previousIndex: number;
  finalIndex: number;
  unitPrice: number;
  unitLabel?: string;
}

export interface AssetDamageItemPayload {
  assetId: string;
  newCondition: AssetCondition;
  deductionAmount: number;
  note?: string;
}

export interface TerminateContractPayload {
  terminationReason: string;
  utilityItems: FinalUtilityItemPayload[];
  assetDamages: AssetDamageItemPayload[];
}

export interface TerminationSettlementPreview {
  depositAmount: number;
  finalUtilityDeduction: number;
  assetDamageDeduction: number;
  depositRefundAmount: number;
  breakdownLines: string[];
}

export interface DocumentUrl {
  url: string;
  fileName: string;
}
