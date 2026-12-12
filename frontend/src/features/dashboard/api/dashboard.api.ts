import { axiosClient } from '@/shared/api/axiosClient';
import type { ApiResponse } from '@/shared/types/api.types';

export interface MonthlyProfitPoint {
  month: string;
  revenue: number;
  expenses: number;
  netProfit: number;
}

export interface DashboardSummary {
  totalBuildings: number;
  totalRooms: number;
  occupiedRooms: number;
  availableRooms: number;
  holdingRooms: number;
  maintenanceRooms: number;
  occupancyRate: number;
  currentMonthRevenue: number;
  currentMonthExpenses: number;
  currentMonthNetProfit: number;
  totalUnpaidDebt: number;
  overdueInvoiceCount: number;
  openMaintenanceCount: number;
  expiringContractsCount: number;
  monthlyTrend: MonthlyProfitPoint[];
}

export const dashboardApi = {
  async getSummary(params?: { buildingId?: string; months?: number }): Promise<DashboardSummary> {
    const response = await axiosClient.get<ApiResponse<DashboardSummary>>('/api/v1/manage/dashboard', {
      params,
    });
    return response.data.data;
  },
};
