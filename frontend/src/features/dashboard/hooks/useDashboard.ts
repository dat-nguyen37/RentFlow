import { useQuery } from '@tanstack/react-query';
import { dashboardApi } from '@/features/dashboard/api/dashboard.api';

export function useDashboardSummaryQuery(filters?: { buildingId?: string; months?: number }) {
  return useQuery({
    queryKey: ['manage-dashboard', filters ?? {}] as const,
    queryFn: () => dashboardApi.getSummary(filters),
  });
}
