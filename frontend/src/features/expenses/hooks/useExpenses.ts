import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { expensesApi } from '@/features/expenses/api/expenses.api';
import type { ExpenseCategory, ExpensePayload } from '@/features/expenses/types/expense.types';

export const EXPENSE_QUERY_KEYS = {
  list: (filters?: { buildingId?: string; month?: string; category?: ExpenseCategory }) =>
    ['expenses', filters ?? {}] as const,
  all: ['expenses'] as const,
  cashflow: (filters?: { buildingId?: string; month?: string }) =>
    ['expenses-cashflow', filters ?? {}] as const,
  cashflowAll: ['expenses-cashflow'] as const,
};

export function useExpensesQuery(filters?: {
  buildingId?: string;
  month?: string;
  category?: ExpenseCategory;
}) {
  return useQuery({
    queryKey: EXPENSE_QUERY_KEYS.list(filters),
    queryFn: () => expensesApi.list(filters),
  });
}

export function useMonthlyCashflowQuery(filters?: { buildingId?: string; month?: string }) {
  return useQuery({
    queryKey: EXPENSE_QUERY_KEYS.cashflow(filters),
    queryFn: () => expensesApi.getCashflow(filters),
  });
}

export function useCreateExpenseMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload: ExpensePayload) => expensesApi.create(payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: EXPENSE_QUERY_KEYS.all });
      queryClient.invalidateQueries({ queryKey: EXPENSE_QUERY_KEYS.cashflowAll });
    },
  });
}

export function useUpdateExpenseMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ expenseId, payload }: { expenseId: string; payload: ExpensePayload }) =>
      expensesApi.update(expenseId, payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: EXPENSE_QUERY_KEYS.all });
      queryClient.invalidateQueries({ queryKey: EXPENSE_QUERY_KEYS.cashflowAll });
    },
  });
}

export function useDeleteExpenseMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (expenseId: string) => expensesApi.remove(expenseId),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: EXPENSE_QUERY_KEYS.all });
      queryClient.invalidateQueries({ queryKey: EXPENSE_QUERY_KEYS.cashflowAll });
    },
  });
}
