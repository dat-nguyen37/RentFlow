import { axiosClient } from '@/shared/api/axiosClient';
import type { ApiResponse, PageResponse } from '@/shared/types/api.types';
import type {
  BookingStatus,
  BookingType,
  CancelBookingPayload,
  ConfirmBookingPayload,
  CreateBookingPayload,
  MarketplaceFilters,
  PublicRoomDetail,
  PublicRoomSummary,
  PublicSearchParams,
  RoomBooking,
} from '@/features/marketplace/types/marketplace.types';

export const marketplaceApi = {
  async searchPublicRooms(params: PublicSearchParams): Promise<PageResponse<PublicRoomSummary>> {
    const queryParams = new URLSearchParams();
    if (params.keyword) queryParams.set('keyword', params.keyword);
    if (params.city) queryParams.set('city', params.city);
    if (params.district) queryParams.set('district', params.district);
    if (params.minRent !== undefined) queryParams.set('minRent', String(params.minRent));
    if (params.maxRent !== undefined) queryParams.set('maxRent', String(params.maxRent));
    if (params.minArea !== undefined) queryParams.set('minArea', String(params.minArea));
    if (params.amenities && params.amenities.length > 0) {
      params.amenities.forEach((item) => queryParams.append('amenities', item));
    }
    queryParams.set('page', String(params.page ?? 0));
    queryParams.set('size', String(params.size ?? 12));

    const response = await axiosClient.get<ApiResponse<PageResponse<PublicRoomSummary>>>(
      `/api/v1/public/rooms?${queryParams.toString()}`,
    );
    return response.data.data;
  },

  async getPublicFilters(): Promise<MarketplaceFilters> {
    const response = await axiosClient.get<ApiResponse<MarketplaceFilters>>('/api/v1/public/rooms/filters');
    return response.data.data;
  },

  async getPublicRoomDetail(roomId: string): Promise<PublicRoomDetail> {
    const response = await axiosClient.get<ApiResponse<PublicRoomDetail>>(`/api/v1/public/rooms/${roomId}`);
    return response.data.data;
  },

  async createPublicBooking(roomId: string, payload: CreateBookingPayload): Promise<RoomBooking> {
    const response = await axiosClient.post<ApiResponse<RoomBooking>>(
      `/api/v1/public/rooms/${roomId}/bookings`,
      payload,
    );
    return response.data.data;
  },

  async listManageBookings(params?: {
    buildingId?: string;
    status?: BookingStatus;
    bookingType?: BookingType;
  }): Promise<RoomBooking[]> {
    const response = await axiosClient.get<ApiResponse<RoomBooking[]>>('/api/v1/manage/bookings', {
      params,
    });
    return response.data.data;
  },

  async confirmBooking(bookingId: string, payload?: ConfirmBookingPayload): Promise<RoomBooking> {
    const response = await axiosClient.patch<ApiResponse<RoomBooking>>(
      `/api/v1/manage/bookings/${bookingId}/confirm`,
      payload ?? {},
    );
    return response.data.data;
  },

  async cancelBooking(bookingId: string, payload?: CancelBookingPayload): Promise<RoomBooking> {
    const response = await axiosClient.patch<ApiResponse<RoomBooking>>(
      `/api/v1/manage/bookings/${bookingId}/cancel`,
      payload ?? {},
    );
    return response.data.data;
  },
};
