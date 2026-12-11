/**
 * Panel listing the validation rules and letting the operator enable/disable each.
 *
 * SECURITY: the backend is authoritative — send the requested state and adopt whatever
 * the server returns, never assuming an optimistic value was accepted. Render rule
 * names as JSX text content; never use dangerouslySetInnerHTML.
 *
 * TODO (apprentice): load rules via `getRules` from ../api/client, render a toggle per
 * rule, and call `updateRule` on change. Handle loading/error/empty states.
 */
export function RulesPanel() {
  return (
    <section aria-labelledby="rules-heading" className="panel">
      <h2 id="rules-heading">Rules</h2>
      {/* TODO: build the rules list with enable/disable toggles per the capstone brief. */}
      <p>Rules panel not implemented yet.</p>
    </section>
  );
}

export default RulesPanel;
