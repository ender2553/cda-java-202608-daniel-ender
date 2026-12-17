import { useEffect, useState } from 'react';
import { getRules, updateRule } from '../api/client';
import type { Rule } from '../types';

/**
 * Panel listing the validation rules and letting the operator enable/disable each.
 *
 * SECURITY: the backend is authoritative — send the requested state and adopt whatever
 * the server returns, never assuming an optimistic value was accepted. Render rule
 * names as JSX text content; never use dangerouslySetInnerHTML.
 *
 * COMPLETE (apprentice): load rules via `getRules` from ../api/client, render a toggle per
 * rule, and call `updateRule` on change. Handle loading/error/empty states.
 */
export function RulesPanel() {
  const [rules, setRules] = useState<Rule[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [pendingIds, setPendingIds] = useState<string[]>([]);
  const [retryToken, setRetryToken] = useState(0);

  useEffect(() => {
    let active = true;

    async function loadRules() {
      setLoading(true);
      setError(null);

      try {
        const loadedRules = await getRules();

        if (active) {
          setRules(loadedRules);
        }
      } catch (err) {
        if (active) {
          setError(
            err instanceof Error
              ? err.message
              : 'Unable to load validation rules.',
          );
        }
      } finally {
        if (active) {
          setLoading(false);
        }
      }
    }

    void loadRules();

    return () => {
      active = false;
    };
  }, [retryToken]);

  async function handleToggle(rule: Rule) {
    const requestedState = !rule.enabled;

    setPendingIds((current) => [...current, rule.id]);
    setError(null);

    try {
      // The server response is authoritative; do not optimistically change the rule.
      const updatedRule = await updateRule(rule.id, requestedState);

      setRules((current) =>
        current.map((item) =>
          item.id === rule.id ? updatedRule : item,
        ),
      );
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : 'Unable to update the validation rule.',
      );
    } finally {
      setPendingIds((current) =>
        current.filter((id) => id !== rule.id),
      );
    }
  }

  return (
    <section aria-labelledby="rules-heading" className="panel">
      <h2 id="rules-heading">Rules</h2>

      {loading && <p role="status">Loading rules...</p>}

      {error && (
        <div role="alert">
          <p>{error}</p>
          {!loading && (
            <button
              type="button"
              onClick={() => setRetryToken((current) => current + 1)}
            >
              Retry
            </button>
          )}
        </div>
      )}

      {!loading && !error && rules.length === 0 && (
        <p>No validation rules found.</p>
      )}

      {!loading && rules.length > 0 && (
        <ul>
          {rules.map((rule) => {
            const pending = pendingIds.includes(rule.id);

            return (
              <li key={rule.id}>
                <span>{rule.name}</span>{' '}
                <label>
                  <input
                    type="checkbox"
                    checked={rule.enabled}
                    disabled={pending}
                    onChange={() => void handleToggle(rule)}
                    aria-label={`Enable ${rule.name}`}
                  />
                  {rule.enabled ? 'Enabled' : 'Disabled'}
                </label>
                {pending && <span role="status"> Updating...</span>}
              </li>
            );
          })}
        </ul>
      )}
    </section>
  );
}

export default RulesPanel;