import { useState, type FormEvent } from 'react';

import { validateTransaction } from '../api/client';
import type {
  PaymentMethod,
  Transaction,
  ValidationResult,
} from '../types';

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
 * COMPLETE (apprentice): build the full form (transactionId, accountId, amount, currency,
 * merchantId, paymentMethod, timestamp, reference), call
 * `validateTransaction` from ../api/client on submit, show the decision, and call
 * `onValidated` on success. See the capstone brief.
 *
 * IMPLEMENTATION NOTE:
 * The form below provides basic browser-side input checks for operator usability.
 * The backend remains authoritative for every validation decision.
 */
export function SubmitTransaction({ onValidated }: SubmitTransactionProps) {
  const [form, setForm] = useState({
    transactionId: '',
    accountId: '',
    amount: '',
    currency: 'USD',
    merchantId: '',
    paymentMethod: 'CARD' as PaymentMethod,
    timestamp: new Date().toISOString().slice(0, 16),
    reference: '',
  });

  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [result, setResult] = useState<ValidationResult | null>(null);

  function updateField(
    event: React.ChangeEvent<HTMLInputElement | HTMLSelectElement>,
  ) {
    const { name, value } = event.target;

    setForm((current) => ({
      ...current,
      [name]: value,
    }));
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();

    setLoading(true);
    setError(null);
    setResult(null);

    const transaction: Transaction = {
      transactionId: form.transactionId.trim(),
      accountId: form.accountId.trim(),
      amount: Number(form.amount),
      currency: form.currency.trim().toUpperCase(),
      merchantId: form.merchantId.trim(),
      paymentMethod: form.paymentMethod,
      timestamp: new Date(form.timestamp).toISOString(),
      reference: form.reference.trim(),
    };

    try {
      const validationResult = await validateTransaction(transaction);

      setResult(validationResult);
      onValidated?.(validationResult);
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : 'An unexpected error occurred while submitting the transaction.',
      );
    } finally {
      setLoading(false);
    }
  }

  return (
    <section aria-labelledby="submit-heading" className="panel">
      <h2 id="submit-heading">Submit Transaction</h2>

      {/* TODO: build the transaction form per the capstone brief. */}

      <form onSubmit={handleSubmit}>
        <div className="form-group">
          <label htmlFor="transactionId">Transaction ID</label>
          <input
            id="transactionId"
            name="transactionId"
            type="text"
            value={form.transactionId}
            onChange={updateField}
            required
          />
        </div>

        <div className="form-group">
          <label htmlFor="accountId">Account ID</label>
          <input
            id="accountId"
            name="accountId"
            type="text"
            value={form.accountId}
            onChange={updateField}
            required
          />
        </div>

        <div className="form-group">
          <label htmlFor="amount">Amount</label>
          <input
            id="amount"
            name="amount"
            type="number"
            min="0.01"
            step="0.01"
            value={form.amount}
            onChange={updateField}
            required
          />
        </div>

        <div className="form-group">
          <label htmlFor="currency">Currency</label>
          <input
            id="currency"
            name="currency"
            type="text"
            maxLength={3}
            value={form.currency}
            onChange={updateField}
            required
          />
        </div>

        <div className="form-group">
          <label htmlFor="merchantId">Merchant ID</label>
          <input
            id="merchantId"
            name="merchantId"
            type="text"
            value={form.merchantId}
            onChange={updateField}
            required
          />
        </div>

        <div className="form-group">
          <label htmlFor="paymentMethod">Payment Method</label>
          <select
            id="paymentMethod"
            name="paymentMethod"
            value={form.paymentMethod}
            onChange={updateField}
            required
          >
            <option value="CARD">Card</option>
            <option value="ACH">ACH</option>
            <option value="WALLET">Wallet</option>
          </select>
        </div>

        <div className="form-group">
          <label htmlFor="timestamp">Transaction Timestamp</label>
          <input
            id="timestamp"
            name="timestamp"
            type="datetime-local"
            value={form.timestamp}
            onChange={updateField}
            required
          />
        </div>

        <div className="form-group">
          <label htmlFor="reference">Reference</label>
          <input
            id="reference"
            name="reference"
            type="text"
            value={form.reference}
            onChange={updateField}
            required
          />
        </div>

        <button type="submit" disabled={loading}>
          {loading ? 'Submitting...' : 'Submit for Validation'}
        </button>
      </form>

      {error && (
        <p role="alert" className="error-message">
          {error}
        </p>
      )}

      {result && (
        <div aria-live="polite" className="validation-result">
          <h3>Validation Result</h3>
          <p>
            Decision: <strong>{result.decision}</strong>
          </p>
          <p>
            Transaction ID: <strong>{result.transactionId}</strong>
          </p>
          {result.reasonCode && (
            <p>
              Reason Code: <strong>{result.reasonCode}</strong>
            </p>
          )}
        </div>
      )}
    </section>
  );
}

export default SubmitTransaction;