import { axiosClient } from '@/shared/api/axiosClient';
import type { ApiResponse } from '@/shared/types/api.types';
import type {
  BuildingExpense,
  CashflowSummary,
  ExpenseCategory,
  ExpensePayload,
} from '@/features/expenses/types/expense.types';

export const expensesApi = {
  async list(params?: {
    buildingId?: string;
    month?: string;
    category?: ExpenseCategory;
  }): Promise<BuildingExpense[]> {
    const response = await axiosClient.get<ApiResponse<BuildingExpense[]>>(
      '/api/v1/manage/expenses',
      { params },
    );
    return response.data.data;
  },

  async getCashflow(params?: { buildingId?: string; month?: string }): Promise<CashflowSummary> {
    const response = await axiosClient.get<ApiResponse<CashflowSummary>>(
      '/api/v1/manage/expenses/cashflow',
      { params },
    );
    return response.data.data;
  },

  async create(payload: ExpensePayload): Promise<BuildingExpense> {
    const response = await axiosClient.post<ApiResponse<BuildingExpense>>(
      '/api/v1/manage/expenses',
      payload,
    );
    return response.data.data;
  },

  async update(expenseId: string, payload: ExpensePayload): Promise<BuildingExpense> {
    const response = await axiosClient.put<ApiResponse<BuildingExpense>>(
      `/api/v1/manage/expenses/${expenseId}`,
      payload,
    );
    return response.data.data;
  },

  async remove(expenseId: string): Promise<void> {
    await axiosClient.delete(`/api/v1/manage/expenses/${expenseId}`);
  },
};
