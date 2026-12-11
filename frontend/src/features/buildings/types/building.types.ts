export interface Building {
  id: string;
  ownerId: string;
  name: string;
  code: string;
  address: string;
  ward: string | null;
  district: string;
  city: string;
  totalFloors: number;
  description: string | null;
  bankCode: string | null;
  bankAccountNumber: string | null;
  bankAccountName: string | null;
  billingDay: number;
  paymentDueDays: number;
  isActive: boolean;
  totalRooms: number;
  availableRooms: number;
  occupiedRooms: number;
  holdingRooms: number;
  maintenanceRooms: number;
  createdAt: string;
  updatedAt: string;
}

export interface BuildingPayload {
  name: string;
  code: string;
  address: string;
  ward?: string;
  district: string;
  city: string;
  totalFloors: number;
  description?: string;
  bankCode?: string;
  bankAccountNumber?: string;
  bankAccountName?: string;
  billingDay: number;
  paymentDueDays: number;
}

export interface BuildingStaff {
  id: string;
  buildingId: string;
  userId: string;
  fullName: string;
  email: string;
  phone: string;
  role: string;
  permissions: Record<string, unknown>;
  createdAt: string;
}

export interface AssignStaffPayload {
  email: string;
  fullName?: string;
  phone?: string;
  password?: string;
  permissions?: Record<string, unknown>;
}

export type ServiceType =
  | 'ELECTRICITY'
  | 'WATER'
  | 'INTERNET'
  | 'PARKING'
  | 'TRASH'
  | 'MANAGEMENT'
  | 'OTHER';

export type PricingModel =
  | 'METER'
  | 'TIERED'
  | 'PER_PERSON'
  | 'FIXED_ROOM'
  | 'PRORATED_RENT';

export interface TierRule {
  fromUsage: number;
  toUsage: number | null;
  unitPrice: number;
}

export interface ServiceConfig {
  id: string;
  buildingId: string;
  serviceType: ServiceType;
  name: string;
  pricingModel: PricingModel;
  unitPrice: number;
  unitLabel: string;
  tierRules: TierRule[] | null;
  isMandatory: boolean;
  isActive: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface ServiceConfigPayload {
  serviceType: ServiceType;
  name: string;
  pricingModel: PricingModel;
  unitPrice: number;
  unitLabel: string;
  tierRules?: TierRule[] | null;
  isMandatory?: boolean;
  isActive?: boolean;
}
