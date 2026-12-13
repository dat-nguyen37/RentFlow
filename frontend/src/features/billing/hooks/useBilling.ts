import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { billingApi } from '@/features/billing/api/billing.api';
import type {
  InvoiceStatus,
  RecordMeterReadingPayload,
  RecordPaymentPayload,
} from '@/features/billing/types/billing.types';

export const BILLING_QUERY_KEYS = {
  meters: (buildingId: string, billingMonth?: string) =>
    ['meter-readings', buildingId, billingMonth ?? ''] as const,
  metersAll: ['meter-readings'] as const,
  invoices: (filters?: { buildingId?: string; billingMonth?: string; status?: InvoiceStatus }) =>
    ['manage-invoices', filters ?? {}] as const,
  invoicesAll: ['manage-invoices'] as const,
  invoiceDetail: (invoiceId: string) => ['manage-invoices', 'detail', invoiceId] as const,
  payments: (invoiceId: string) => ['manage-invoices', invoiceId, 'payments'] as const,
};

export function useMeterReadingsQuery(buildingId: string | null, billingMonth?: string) {
  return useQuery({
    queryKey: BILLING_QUERY_KEYS.meters(buildingId ?? '', billingMonth),
    queryFn: () => billingApi.listMeterReadings({ buildingId: buildingId!, billingMonth }),
    enabled: Boolean(buildingId),
  });
}

export function useRecordMeterReadingMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload: RecordMeterReadingPayload) => billingApi.recordMeterReading(payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: BILLING_QUERY_KEYS.metersAll });
    },
  });
}

export function useManageInvoicesQuery(filters?: {
  buildingId?: string;
  billingMonth?: string;
  status?: InvoiceStatus;
}) {
  return useQuery({
    queryKey: BILLING_QUERY_KEYS.invoices(filters),
    queryFn: () => billingApi.listInvoices(filters),
  });
}

export function useInvoiceDetailQuery(invoiceId: string | null) {
  return useQuery({
    queryKey: BILLING_QUERY_KEYS.invoiceDetail(invoiceId ?? ''),
    queryFn: () => billingApi.getInvoice(invoiceId!),
    enabled: Boolean(invoiceId),
  });
}

export function useGenerateBatchInvoicesMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload: { buildingId: string; billingMonth: string }) =>
      billingApi.generateBatchInvoices(payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: BILLING_QUERY_KEYS.invoicesAll });
    },
  });
}

export function useAddInvoiceAdjustmentMutation(invoiceId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload: { description: string; amount: number }) =>
      billingApi.addAdjustment(invoiceId, payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: BILLING_QUERY_KEYS.invoicesAll });
      queryClient.invalidateQueries({ queryKey: BILLING_QUERY_KEYS.invoiceDetail(invoiceId) });
    },
  });
}

export function useIssueInvoiceMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (invoiceId: string) => billingApi.issueInvoice(invoiceId),
    onSuccess: (updated) => {
      queryClient.invalidateQueries({ queryKey: BILLING_QUERY_KEYS.invoicesAll });
      queryClient.invalidateQueries({ queryKey: BILLING_QUERY_KEYS.invoiceDetail(updated.id) });
    },
  });
}

export function useIssueBatchInvoicesMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ buildingId, billingMonth }: { buildingId: string; billingMonth: string }) =>
      billingApi.issueBatchInvoices(buildingId, billingMonth),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: BILLING_QUERY_KEYS.invoicesAll });
    },
  });
}

export function useInvoicePaymentsQuery(invoiceId: string | null) {
  return useQuery({
    queryKey: BILLING_QUERY_KEYS.payments(invoiceId ?? ''),
    queryFn: () => billingApi.listPayments(invoiceId!),
    enabled: Boolean(invoiceId),
  });
}

export function useRecordPaymentMutation(invoiceId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload: RecordPaymentPayload) => billingApi.recordPayment(invoiceId, payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: BILLING_QUERY_KEYS.payments(invoiceId) });
      queryClient.invalidateQueries({ queryKey: BILLING_QUERY_KEYS.invoiceDetail(invoiceId) });
      queryClient.invalidateQueries({ queryKey: BILLING_QUERY_KEYS.invoicesAll });
      queryClient.invalidateQueries({ queryKey: ['expenses-cashflow'] });
    },
  });
}

export function useSimulateSepayMutation(invoiceId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (amount?: number) => billingApi.simulateSepayPayment(invoiceId, amount),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: BILLING_QUERY_KEYS.payments(invoiceId) });
      queryClient.invalidateQueries({ queryKey: BILLING_QUERY_KEYS.invoiceDetail(invoiceId) });
      queryClient.invalidateQueries({ queryKey: BILLING_QUERY_KEYS.invoicesAll });
      queryClient.invalidateQueries({ queryKey: ['expenses-cashflow'] });
      queryClient.invalidateQueries({ queryKey: ['manage-dashboard'] });
    },
  });
}
