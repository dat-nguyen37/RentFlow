export type ExpenseCategory =
  | 'ELECTRICITY_MAIN'
  | 'WATER_MAIN'
  | 'INTERNET_MAIN'
  | 'REPAIR'
  | 'MAINTENANCE'
  | 'CLEANING'
  | 'STAFF_SALARY'
  | 'TAX_FEE'
  | 'OTHER';

export interface BuildingExpense {
  id: string;
  buildingId: string;
  buildingName: string;
  roomId: string | null;
  roomNumber: string | null;
  category: ExpenseCategory;
  title: string;
  amount: number;
  expenseDate: string;
  recordedBy: string;
  recordedByName: string;
  notes: string | null;
  createdAt: string;
}

export interface ExpensePayload {
  buildingId: string;
  roomId?: string;
  category: ExpenseCategory;
  title: string;
  amount: number;
  expenseDate: string;
  notes?: string;
}

export interface CashflowSummary {
  month: string;
  totalCollected: number;
  totalExpenses: number;
  netProfit: number;
  expenseCount: number;
}
