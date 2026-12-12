import type { ServiceType } from '@/features/buildings/types/building.types';

export type InvoiceStatus = 'DRAFT' | 'ISSUED' | 'PARTIALLY_PAID' | 'PAID' | 'OVERDUE' | 'VOID';

export type PaymentMethod = 'BANK_TRANSFER' | 'VIETQR' | 'CASH' | 'MOMO' | 'OTHER';

export interface MeterReading {
  id: string;
  buildingId: string;
  roomId: string;
  roomNumber: string;
  serviceConfigId: string;
  serviceName: string;
  serviceType: ServiceType | null;
  unitLabel: string;
  billingMonth: string;
  previousIndex: number;
  currentIndex: number;
  usageAmount: number;
  photoKey: string;
  photoUrl: string;
  recordedBy: string;
  recordedByName: string;
  recordedAt: string;
  notes: string | null;
}

export interface RecordMeterReadingPayload {
  roomId: string;
  serviceConfigId: string;
  billingMonth: string;
  previousIndex: number;
  currentIndex: number;
  photoKey: string;
  notes?: string;
}

export interface InvoiceItem {
  id: string;
  itemType: string;
  description: string;
  quantity: number;
  unitLabel: string | null;
  unitPriceSnapshot: number;
  amount: number;
  meterReadingId: string | null;
  metadata: Record<string, unknown> | null;
}

export interface Invoice {
  id: string;
  invoiceCode: string;
  buildingId: string;
  buildingName: string;
  buildingCode: string;
  bankCode: string | null;
  bankAccountNumber: string | null;
  bankAccountName: string | null;
  roomId: string;
  roomNumber: string;
  contractId: string;
  tenantUserId: string;
  tenantFullName: string;
  tenantPhone: string;
  tenantEmail: string;
  billingMonth: string;
  issueDate: string;
  dueDate: string;
  subtotalAmount: number;
  adjustmentAmount: number;
  totalAmount: number;
  paidAmount: number;
  remainingAmount: number;
  status: InvoiceStatus;
  hasPdf: boolean;
  vietqrUrl: string | null;
  notes: string | null;
  issuedAt: string | null;
  paidAt: string | null;
  items: InvoiceItem[];
  createdAt: string;
}

export interface PaymentTransaction {
  id: string;
  invoiceId: string;
  buildingId: string;
  amount: number;
  paymentMethod: PaymentMethod;
  transactionRef: string | null;
  paidAt: string;
  recordedBy: string;
  recordedByName: string;
  notes: string | null;
}

export interface RecordPaymentPayload {
  amount: number;
  paymentMethod: PaymentMethod;
  transactionRef?: string;
  notes?: string;
}
