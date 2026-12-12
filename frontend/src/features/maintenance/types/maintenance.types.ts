export type MaintenanceCategory =
  | 'ELECTRICAL'
  | 'PLUMBING'
  | 'APPLIANCE'
  | 'STRUCTURAL'
  | 'INTERNET'
  | 'OTHER';

export type MaintenancePriority = 'LOW' | 'MEDIUM' | 'HIGH' | 'URGENT';

export type MaintenanceStatus = 'OPEN' | 'IN_PROGRESS' | 'RESOLVED' | 'CLOSED' | 'CANCELLED';

export interface MaintenanceTicket {
  id: string;
  buildingId: string;
  buildingName: string;
  roomId: string;
  roomNumber: string;
  contractId: string | null;
  reportedBy: string;
  reportedByName: string;
  reportedByPhone: string;
  title: string;
  description: string;
  category: MaintenanceCategory;
  priority: MaintenancePriority;
  status: MaintenanceStatus;
  photos: string[];
  resolutionNotes: string | null;
  resolvedAt: string | null;
  estimatedCost: number;
  actualCost: number;
  createdAt: string;
  updatedAt: string;
}

export interface CreateMaintenanceTicketPayload {
  contractId?: string;
  title: string;
  description: string;
  category: MaintenanceCategory;
  priority?: MaintenancePriority;
}

export interface UpdateMaintenanceTicketPayload {
  status: MaintenanceStatus;
  priority?: MaintenancePriority;
  resolutionNotes?: string;
  estimatedCost?: number;
  actualCost?: number;
}
