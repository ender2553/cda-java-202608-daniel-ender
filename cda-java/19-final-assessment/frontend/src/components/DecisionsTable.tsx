import { useEffect, useState } from 'react';

import { getDecisions } from '../api/client';
import type { DecisionRecord } from '../types';

interface DecisionsTableProps {
  /** Bumping this value should trigger a reload (e.g. after a submit). */
  refreshToken?: number;
}

/**
 * Table of previously evaluated validation decisions (the audit trail).
 *
 * SECURITY: render every server-supplied cell value as JSX text content — React
 * escapes it, so no markup injection. Never use dangerouslySetInnerHTML.
 *
 * TODO (apprentice): load decisions via `getDecisions` from ../api/client (reload when
 * `refreshToken` changes), render them in a table (transactionId, decision, reasonCode,
 * evaluatedAt), and handle loading/error/empty states.
 *
 * IMPLEMENTATION NOTE:
 * Decisions are retrieved from the backend. All displayed values remain JSX text
 * content, and the backend remains the authoritative source of audit records.
 */
export function DecisionsTable({ refreshToken = 0 }: DecisionsTableProps) {
  const [decisions, setDecisions] = useState<DecisionRecord[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [retryToken, setRetryToken] = useState(0);

  useEffect(() => {
    let active = true;

    async function loadDecisions() {
      setLoading(true);
      setError(null);

      try {
        const records = await getDecisions();

        if (active) {
          setDecisions(records ?? []);
        }
      } catch (err) {
        if (active) {
          setError(
            err instanceof Error
              ? err.message
              : 'Unable to load validation decisions.',
          );
        }
      } finally {
        if (active) {
          setLoading(false);
        }
      }
    }

    void loadDecisions();

    return () => {
      active = false;
    };
  }, [refreshToken, retryToken]);

  return (
    <section aria-labelledby="decisions-heading" className="panel">
      <h2 id="decisions-heading">Decisions</h2>

      {/* TODO: build the decisions table per the capstone brief. */}

      {loading && <p role="status">Loading decisions...</p>}

      {error && (
        <div>
          <p role="alert">{error}</p>
          <button
            type="button"
            onClick={() => setRetryToken((current) => current + 1)}
          >
            Retry
          </button>
        </div>
      )}

      {!loading && !error && decisions.length === 0 && (
        <p>No validation decisions have been recorded yet.</p>
      )}

      {!loading && !error && decisions.length > 0 && (
        <div className="table-container">
          <table>
            <caption>Previously evaluated transactions</caption>
            <thead>
              <tr>
                <th scope="col">Transaction ID</th>
                <th scope="col">Decision</th>
                <th scope="col">Reason Code</th>
                <th scope="col">Evaluated At</th>
              </tr>
            </thead>
            <tbody>
              {decisions.map((record) => (
                <tr key={record.id}>
                  <td>{record.transactionId}</td>
                  <td>{record.decision}</td>
                  <td>{record.reasonCode ?? '—'}</td>
                  <td>{record.evaluatedAt}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </section>
  );
}

export default DecisionsTable;