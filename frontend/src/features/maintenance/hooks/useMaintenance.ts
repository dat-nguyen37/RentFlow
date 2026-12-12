import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { maintenanceApi } from '@/features/maintenance/api/maintenance.api';
import type {
  CreateMaintenanceTicketPayload,
  MaintenancePriority,
  MaintenanceStatus,
  UpdateMaintenanceTicketPayload,
} from '@/features/maintenance/types/maintenance.types';

export function useManageMaintenanceQuery(filters?: {
  buildingId?: string;
  status?: MaintenanceStatus;
  priority?: MaintenancePriority;
}) {
  return useQuery({
    queryKey: ['manage-maintenance', filters ?? {}] as const,
    queryFn: () => maintenanceApi.listManage(filters),
  });
}

export function useUpdateMaintenanceMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({
      ticketId,
      payload,
    }: {
      ticketId: string;
      payload: UpdateMaintenanceTicketPayload;
    }) => maintenanceApi.updateManage(ticketId, payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['manage-maintenance'] });
      queryClient.invalidateQueries({ queryKey: ['manage-dashboard'] });
    },
  });
}

export function useTenantMaintenanceQuery() {
  return useQuery({
    queryKey: ['tenant-maintenance'] as const,
    queryFn: maintenanceApi.listTenant,
  });
}

export function useCreateTenantMaintenanceMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload: CreateMaintenanceTicketPayload) => maintenanceApi.createTenant(payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['tenant-maintenance'] });
    },
  });
}
