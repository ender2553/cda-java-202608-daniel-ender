import type { ValidationResult } from '../types';

interface SubmitTransactionProps {
  /** Called after a successful validation so siblings (e.g. the decisions
   *  table) can refresh. */
  onValidated?: (result: ValidationResult) => void;
}

/**
 * Operator form for submitting a transaction to the Transaction Validation Service.
 *
 * SECURITY: any client-side form validation you add is for UX ONLY — the backend is
 * the authority for all validation and is the source of truth for the
 * ACCEPTED/REJECTED decision. Render server-supplied strings (decision, reasonCode)
 * as JSX text content only; never use dangerouslySetInnerHTML.
 *
 * TODO (apprentice): build the full form (transactionId, accountId, amount, currency,
 * merchantId, paymentMethod, timestamp, reference), call
 * `validateTransaction` from ../api/client on submit, show the decision, and call
 * `onValidated` on success. See the capstone brief.
 */
export function SubmitTransaction({ onValidated }: SubmitTransactionProps) {
  void onValidated;
  return (
    <section aria-labelledby="submit-heading" className="panel">
      <h2 id="submit-heading">Submit Transaction</h2>
      {/* TODO: build the transaction form per the capstone brief. */}
      <p>Submit-transaction form not implemented yet.</p>
    </section>
  );
}

export default SubmitTransaction;
