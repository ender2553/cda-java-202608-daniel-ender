import { describe, it, expect } from 'vitest';

/**
 * TEST SCAFFOLD — apprentice work.
 *
 * TODO (apprentice): test the typed API client in ./client once you implement it.
 * Mock `globalThis.fetch` and cover, for each function:
 *  - validateTransaction — POSTs the transaction, returns the ValidationResult,
 *    throws ApiError on non-2xx and on network failure.
 *  - getDecisions / getRules — GET + parse, throw ApiError on failure.
 *  - updateRule — PUTs { enabled }, url-encodes the id, returns the Rule,
 *    handles a 204 No Content.
 *
 * See src/App.test.tsx for a working render/query/assert example, and the capstone
 * brief for the full API contract. Remove the `.skip` and the placeholder below once
 * you start. The 80% coverage gate fails until these exist.
 */
describe.skip('api/client', () => {
  it('TODO: test validateTransaction / getDecisions / getRules / updateRule', () => {
    expect(true).toBe(true);
  });
});
