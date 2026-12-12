import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { tenantPortalApi } from '@/features/tenant-portal/api/tenantPortal.api';

export function useTenantInvoicesQuery() {
  return useQuery({
    queryKey: ['tenant-invoices'] as const,
    queryFn: tenantPortalApi.listMyInvoices,
  });
}

export function useTenantMeterReadingsQuery(billingMonth?: string) {
  return useQuery({
    queryKey: ['tenant-meter-readings', billingMonth ?? ''] as const,
    queryFn: () => tenantPortalApi.listMyMeterReadings(billingMonth),
  });
}

export function useMyNotificationsQuery() {
  return useQuery({
    queryKey: ['my-notifications'] as const,
    queryFn: tenantPortalApi.listMyNotifications,
  });
}

export function useMarkNotificationReadMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (id: string) => tenantPortalApi.markNotificationRead(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['my-notifications'] });
    },
  });
}
