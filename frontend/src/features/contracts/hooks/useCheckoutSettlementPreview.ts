import { useMemo } from 'react';
import type {
  AssetDamageItemPayload,
  FinalUtilityItemPayload,
} from '@/features/contracts/types/contract.types';

export interface CheckoutSettlementSummary {
  depositAmount: number;
  finalUtilityDeduction: number;
  assetDamageDeduction: number;
  depositRefundAmount: number;
  hasInvalidUtilityIndex: boolean;
}

/**
 * Computes real-time checkout settlement preview before invoking the backend termination endpoint.
 */
export function useCheckoutSettlementPreview(
  depositAmount: number,
  utilityItems: FinalUtilityItemPayload[],
  assetDamages: AssetDamageItemPayload[],
): CheckoutSettlementSummary {
  return useMemo(() => {
    let hasInvalidUtilityIndex = false;
    let finalUtilityDeduction = 0;

    for (const item of utilityItems) {
      const prev = Number(item.previousIndex) || 0;
      const fin = Number(item.finalIndex) || 0;
      const price = Number(item.unitPrice) || 0;
      if (fin < prev) {
        hasInvalidUtilityIndex = true;
      } else {
        finalUtilityDeduction += Math.round((fin - prev) * price);
      }
    }

    const assetDamageDeduction = assetDamages.reduce(
      (sum, item) => sum + Math.max(0, Math.round(Number(item.deductionAmount) || 0)),
      0,
    );

    const safeDeposit = Math.round(Number(depositAmount) || 0);
    const depositRefundAmount = safeDeposit - finalUtilityDeduction - assetDamageDeduction;

    return {
      depositAmount: safeDeposit,
      finalUtilityDeduction,
      assetDamageDeduction,
      depositRefundAmount,
      hasInvalidUtilityIndex,
    };
  }, [assetDamages, depositAmount, utilityItems]);
}
