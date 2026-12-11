import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { buildingsApi } from '@/features/buildings/api/buildings.api';
import type {
  AssignStaffPayload,
  BuildingPayload,
  ServiceConfigPayload,
} from '@/features/buildings/types/building.types';

export const BUILDING_QUERY_KEYS = {
  all: ['buildings'] as const,
  detail: (buildingId: string) => ['buildings', buildingId] as const,
  staff: (buildingId: string) => ['buildings', buildingId, 'staff'] as const,
  services: (buildingId: string) => ['buildings', buildingId, 'services'] as const,
};

export function useBuildingsQuery() {
  return useQuery({
    queryKey: BUILDING_QUERY_KEYS.all,
    queryFn: buildingsApi.list,
  });
}

export function useCreateBuildingMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload: BuildingPayload) => buildingsApi.create(payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: BUILDING_QUERY_KEYS.all });
    },
  });
}

export function useUpdateBuildingMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ buildingId, payload }: { buildingId: string; payload: BuildingPayload }) =>
      buildingsApi.update(buildingId, payload),
    onSuccess: (_data, variables) => {
      queryClient.invalidateQueries({ queryKey: BUILDING_QUERY_KEYS.all });
      queryClient.invalidateQueries({ queryKey: BUILDING_QUERY_KEYS.detail(variables.buildingId) });
    },
  });
}

export function useDeleteBuildingMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (buildingId: string) => buildingsApi.remove(buildingId),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: BUILDING_QUERY_KEYS.all });
    },
  });
}

export function useBuildingStaffQuery(buildingId: string | null) {
  return useQuery({
    queryKey: BUILDING_QUERY_KEYS.staff(buildingId ?? ''),
    queryFn: () => buildingsApi.listStaff(buildingId!),
    enabled: Boolean(buildingId),
  });
}

export function useAssignBuildingStaffMutation(buildingId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload: AssignStaffPayload) => buildingsApi.assignStaff(buildingId, payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: BUILDING_QUERY_KEYS.staff(buildingId) });
    },
  });
}

export function useRemoveBuildingStaffMutation(buildingId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (staffId: string) => buildingsApi.removeStaff(buildingId, staffId),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: BUILDING_QUERY_KEYS.staff(buildingId) });
    },
  });
}

export function useBuildingServicesQuery(buildingId: string | null) {
  return useQuery({
    queryKey: BUILDING_QUERY_KEYS.services(buildingId ?? ''),
    queryFn: () => buildingsApi.listServices(buildingId!),
    enabled: Boolean(buildingId),
  });
}

export function useCreateServiceConfigMutation(buildingId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload: ServiceConfigPayload) => buildingsApi.createService(buildingId, payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: BUILDING_QUERY_KEYS.services(buildingId) });
    },
  });
}

export function useUpdateServiceConfigMutation(buildingId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ serviceId, payload }: { serviceId: string; payload: ServiceConfigPayload }) =>
      buildingsApi.updateService(buildingId, serviceId, payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: BUILDING_QUERY_KEYS.services(buildingId) });
    },
  });
}

export function useDeleteServiceConfigMutation(buildingId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (serviceId: string) => buildingsApi.deleteService(buildingId, serviceId),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: BUILDING_QUERY_KEYS.services(buildingId) });
    },
  });
}
