import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { BUILDING_QUERY_KEYS } from '@/features/buildings/hooks/useBuildings';
import { contractsApi } from '@/features/contracts/api/contracts.api';
import type {
  ContractMemberPayload,
  ContractStatus,
  CreateContractPayload,
  SignContractPayload,
  TerminateContractPayload,
} from '@/features/contracts/types/contract.types';
import { MARKETPLACE_QUERY_KEYS } from '@/features/marketplace/hooks/useMarketplace';

export const CONTRACT_QUERY_KEYS = {
  manageList: (filters?: { buildingId?: string; status?: ContractStatus }) =>
    ['manage-contracts', filters ?? {}] as const,
  manageAll: ['manage-contracts'] as const,
  detail: (contractId: string) => ['manage-contracts', 'detail', contractId] as const,
  members: (contractId: string) => ['manage-contracts', contractId, 'members'] as const,
  tenantList: ['tenant-contracts'] as const,
};

export function useManageContractsQuery(filters?: {
  buildingId?: string;
  status?: ContractStatus;
}) {
  return useQuery({
    queryKey: CONTRACT_QUERY_KEYS.manageList(filters),
    queryFn: () => contractsApi.listManage(filters),
  });
}

export function useManageContractDetailQuery(contractId: string | null) {
  return useQuery({
    queryKey: CONTRACT_QUERY_KEYS.detail(contractId ?? ''),
    queryFn: () => contractsApi.getManage(contractId!),
    enabled: Boolean(contractId),
  });
}

export function useCreateContractMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload: CreateContractPayload) => contractsApi.create(payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: CONTRACT_QUERY_KEYS.manageAll });
      queryClient.invalidateQueries({ queryKey: MARKETPLACE_QUERY_KEYS.manageBookingsAll });
      queryClient.invalidateQueries({ queryKey: BUILDING_QUERY_KEYS.all });
      queryClient.invalidateQueries({ queryKey: ['rooms'] });
    },
  });
}

export function useSignContractManageMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ contractId, payload }: { contractId: string; payload: SignContractPayload }) =>
      contractsApi.signAsManage(contractId, payload),
    onSuccess: (updated) => {
      queryClient.invalidateQueries({ queryKey: CONTRACT_QUERY_KEYS.manageAll });
      queryClient.invalidateQueries({ queryKey: CONTRACT_QUERY_KEYS.detail(updated.id) });
      queryClient.invalidateQueries({ queryKey: BUILDING_QUERY_KEYS.all });
      queryClient.invalidateQueries({ queryKey: ['rooms'] });
    },
  });
}

export function useTerminateContractMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({
      contractId,
      payload,
    }: {
      contractId: string;
      payload: TerminateContractPayload;
    }) => contractsApi.terminate(contractId, payload),
    onSuccess: (updated) => {
      queryClient.invalidateQueries({ queryKey: CONTRACT_QUERY_KEYS.manageAll });
      queryClient.invalidateQueries({ queryKey: CONTRACT_QUERY_KEYS.detail(updated.id) });
      queryClient.invalidateQueries({ queryKey: BUILDING_QUERY_KEYS.all });
      queryClient.invalidateQueries({ queryKey: ['rooms'] });
    },
  });
}

export function useContractMembersQuery(contractId: string | null) {
  return useQuery({
    queryKey: CONTRACT_QUERY_KEYS.members(contractId ?? ''),
    queryFn: () => contractsApi.listMembers(contractId!),
    enabled: Boolean(contractId),
  });
}

export function useAddContractMemberMutation(contractId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload: ContractMemberPayload) => contractsApi.addMember(contractId, payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: CONTRACT_QUERY_KEYS.members(contractId) });
      queryClient.invalidateQueries({ queryKey: CONTRACT_QUERY_KEYS.detail(contractId) });
      queryClient.invalidateQueries({ queryKey: CONTRACT_QUERY_KEYS.manageAll });
    },
  });
}

export function useUpdateContractMemberMutation(contractId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ memberId, payload }: { memberId: string; payload: ContractMemberPayload }) =>
      contractsApi.updateMember(contractId, memberId, payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: CONTRACT_QUERY_KEYS.members(contractId) });
    },
  });
}

export function useRemoveContractMemberMutation(contractId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (memberId: string) => contractsApi.removeMember(contractId, memberId),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: CONTRACT_QUERY_KEYS.members(contractId) });
      queryClient.invalidateQueries({ queryKey: CONTRACT_QUERY_KEYS.detail(contractId) });
      queryClient.invalidateQueries({ queryKey: CONTRACT_QUERY_KEYS.manageAll });
    },
  });
}

// Tenant Portal Hooks
export function useTenantContractsQuery() {
  return useQuery({
    queryKey: CONTRACT_QUERY_KEYS.tenantList,
    queryFn: contractsApi.listTenant,
  });
}

export function useSignContractTenantMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ contractId, signatureBase64 }: { contractId: string; signatureBase64: string }) =>
      contractsApi.signAsTenant(contractId, signatureBase64),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: CONTRACT_QUERY_KEYS.tenantList });
    },
  });
}
