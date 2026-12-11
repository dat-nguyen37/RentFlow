export type RoomStatus = 'AVAILABLE' | 'HOLDING' | 'OCCUPIED' | 'MAINTENANCE';

export type AssetCondition = 'NEW' | 'GOOD' | 'FAIR' | 'DAMAGED' | 'MISSING';

export interface Room {
  id: string;
  buildingId: string;
  roomNumber: string;
  floor: number;
  areaSqm: number;
  baseRent: number;
  defaultDeposit: number;
  maxOccupants: number;
  status: RoomStatus;
  isListed: boolean;
  listingTitle: string | null;
  description: string | null;
  amenities: string[];
  photos: string[];
  assetCount: number;
  version: number;
  createdAt: string;
  updatedAt: string;
}

export interface RoomPayload {
  roomNumber: string;
  floor: number;
  areaSqm: number;
  baseRent: number;
  defaultDeposit: number;
  maxOccupants: number;
  status?: RoomStatus;
  isListed?: boolean;
  listingTitle?: string;
  description?: string;
  amenities?: string[];
}

export interface RoomListingPayload {
  isListed: boolean;
  listingTitle?: string;
  description?: string;
}

export interface RoomAsset {
  id: string;
  roomId: string;
  name: string;
  category: string;
  quantity: number;
  condition: AssetCondition;
  purchaseValue: number;
  compensationValue: number;
  notes: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface RoomAssetPayload {
  name: string;
  category: string;
  quantity: number;
  condition: AssetCondition;
  purchaseValue: number;
  compensationValue: number;
  notes?: string;
}

export interface PresignedPhotoUploadResponse {
  uploadUrl: string;
  objectKey: string;
  publicUrl: string;
}
