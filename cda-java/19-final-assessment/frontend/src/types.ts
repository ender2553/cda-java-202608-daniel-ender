// Shared domain types for the Validation Console.
// These mirror the backend API contract exactly — do not deviate from the
// shapes the Transaction Validation Service publishes.

export type PaymentMethod = 'CARD' | 'ACH' | 'WALLET';

export type Decision = 'ACCEPTED' | 'REJECTED';

/** A payment transaction submitted for validation. */
export interface Transaction {
  transactionId: string;
  accountId: string;
  amount: number;
  currency: string;
  merchantId: string;
  paymentMethod: PaymentMethod;
  timestamp: string;
  reference: string;
}

/** Response from POST /api/validate. */
export interface ValidationResult {
  decision: Decision;
  reasonCode: string | null;
  transactionId: string;
}

/** A persisted decision record from GET /api/decisions. */
export interface DecisionRecord {
  id: string;
  transactionId: string;
  decision: Decision;
  reasonCode: string | null;
  evaluatedAt: string;
}

/** A validation rule from GET /api/rules. */
export interface Rule {
  id: string;
  name: string;
  enabled: boolean;
}
