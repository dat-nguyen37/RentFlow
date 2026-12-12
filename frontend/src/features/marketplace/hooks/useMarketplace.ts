import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { BUILDING_QUERY_KEYS } from '@/features/buildings/hooks/useBuildings';
import { marketplaceApi } from '@/features/marketplace/api/marketplace.api';
import type {
  BookingStatus,
  BookingType,
  CancelBookingPayload,
  ConfirmBookingPayload,
  CreateBookingPayload,
  PublicSearchParams,
} from '@/features/marketplace/types/marketplace.types';

export const MARKETPLACE_QUERY_KEYS = {
  publicList: (params: PublicSearchParams) => ['public-rooms', params] as const,
  publicFilters: ['public-rooms', 'filters'] as const,
  publicDetail: (roomId: string) => ['public-rooms', 'detail', roomId] as const,
  manageBookings: (filters?: {
    buildingId?: string;
    status?: BookingStatus;
    bookingType?: BookingType;
  }) => ['manage-bookings', filters ?? {}] as const,
  manageBookingsAll: ['manage-bookings'] as const,
};

export function usePublicRoomsQuery(params: PublicSearchParams) {
  return useQuery({
    queryKey: MARKETPLACE_QUERY_KEYS.publicList(params),
    queryFn: () => marketplaceApi.searchPublicRooms(params),
  });
}

export function usePublicFiltersQuery() {
  return useQuery({
    queryKey: MARKETPLACE_QUERY_KEYS.publicFilters,
    queryFn: marketplaceApi.getPublicFilters,
    staleTime: 60_000,
  });
}

export function usePublicRoomDetailQuery(roomId: string | undefined) {
  return useQuery({
    queryKey: MARKETPLACE_QUERY_KEYS.publicDetail(roomId ?? ''),
    queryFn: () => marketplaceApi.getPublicRoomDetail(roomId!),
    enabled: Boolean(roomId),
  });
}

export function useCreatePublicBookingMutation(roomId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload: CreateBookingPayload) => marketplaceApi.createPublicBooking(roomId, payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: MARKETPLACE_QUERY_KEYS.publicDetail(roomId) });
      queryClient.invalidateQueries({ queryKey: ['public-rooms'] });
    },
  });
}

export function useManageBookingsQuery(filters?: {
  buildingId?: string;
  status?: BookingStatus;
  bookingType?: BookingType;
}) {
  return useQuery({
    queryKey: MARKETPLACE_QUERY_KEYS.manageBookings(filters),
    queryFn: () => marketplaceApi.listManageBookings(filters),
  });
}

export function useConfirmBookingMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ bookingId, payload }: { bookingId: string; payload?: ConfirmBookingPayload }) =>
      marketplaceApi.confirmBooking(bookingId, payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: MARKETPLACE_QUERY_KEYS.manageBookingsAll });
      queryClient.invalidateQueries({ queryKey: BUILDING_QUERY_KEYS.all });
      queryClient.invalidateQueries({ queryKey: ['rooms'] });
    },
  });
}

export function useCancelBookingMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ bookingId, payload }: { bookingId: string; payload?: CancelBookingPayload }) =>
      marketplaceApi.cancelBooking(bookingId, payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: MARKETPLACE_QUERY_KEYS.manageBookingsAll });
      queryClient.invalidateQueries({ queryKey: BUILDING_QUERY_KEYS.all });
      queryClient.invalidateQueries({ queryKey: ['rooms'] });
    },
  });
}
