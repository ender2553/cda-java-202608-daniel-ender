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
 */
export function DecisionsTable({ refreshToken = 0 }: DecisionsTableProps) {
  void refreshToken;
  return (
    <section aria-labelledby="decisions-heading" className="panel">
      <h2 id="decisions-heading">Decisions</h2>
      {/* TODO: build the decisions table per the capstone brief. */}
      <p>Decisions table not implemented yet.</p>
    </section>
  );
}

export default DecisionsTable;
