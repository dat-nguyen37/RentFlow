import type { ServiceConfig } from '@/features/buildings/types/building.types';
import type { RoomAsset, RoomStatus } from '@/features/rooms/types/room.types';

export type BookingType = 'VIEWING' | 'HOLD_DEPOSIT';

export type BookingStatus =
  | 'PENDING'
  | 'CONFIRMED'
  | 'CANCELLED'
  | 'EXPIRED'
  | 'CONVERTED_TO_CONTRACT';

export interface PublicRoomSummary {
  id: string;
  buildingId: string;
  buildingName: string;
  buildingCode: string;
  address: string;
  ward: string | null;
  district: string;
  city: string;
  roomNumber: string;
  floor: number;
  areaSqm: number;
  baseRent: number;
  defaultDeposit: number;
  maxOccupants: number;
  status: RoomStatus;
  listingTitle: string | null;
  description: string | null;
  amenities: string[];
  photos: string[];
  updatedAt: string;
}

export interface PublicRoomDetail extends PublicRoomSummary {
  totalFloors: number;
  buildingDescription: string | null;
  bankCode: string | null;
  bankAccountNumber: string | null;
  bankAccountName: string | null;
  suggestedHoldDeposit: number;
  services: ServiceConfig[];
  assets: RoomAsset[];
}

export interface MarketplaceFilters {
  cities: string[];
  districtsByCity: Record<string, string[]>;
}

export interface PublicSearchParams {
  keyword?: string;
  city?: string;
  district?: string;
  minRent?: number;
  maxRent?: number;
  minArea?: number;
  amenities?: string[];
  page?: number;
  size?: number;
}

export interface CreateBookingPayload {
  bookingType: BookingType;
  guestName: string;
  guestPhone: string;
  guestEmail?: string;
  guestNote?: string;
  viewingScheduledAt?: string;
  holdDepositAmount?: number;
  holdHours?: number;
}

export interface ConfirmBookingPayload {
  holdDepositPaid?: number;
  note?: string;
}

export interface CancelBookingPayload {
  reason?: string;
}

export interface RoomBooking {
  id: string;
  buildingId: string;
  buildingName: string;
  buildingCode: string;
  roomId: string;
  roomNumber: string;
  roomStatus: RoomStatus | null;
  roomBaseRent: number;
  bookingType: BookingType;
  status: BookingStatus;
  guestName: string;
  guestPhone: string;
  guestEmail: string | null;
  guestNote: string | null;
  viewingScheduledAt: string | null;
  holdDepositAmount: number;
  holdDepositPaid: number;
  holdExpiresAt: string | null;
  confirmedBy: string | null;
  confirmedByName: string | null;
  confirmedAt: string | null;
  cancelledReason: string | null;
  createdAt: string;
  updatedAt: string;
}
