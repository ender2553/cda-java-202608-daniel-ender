// Typed API client wrapping fetch for the Transaction Validation Service.
//
// SECURITY: The backend is the sole authority for validation decisions and rule
// state. This client only transports requests/responses; it performs NO trust
// decisions of its own. All response values must be returned as plain data and
// rendered through React (which escapes by default) — never via
// dangerouslySetInnerHTML — so server-supplied strings cannot inject markup.
//
// TODO (apprentice): implement the four API functions below. The typed signatures,
// the ApiError class, and the API base URL are provided. Build a small `request`
// helper that calls fetch, throws ApiError on a non-2xx response or transport
// failure, and parses JSON. See README + docs for the API contract.

import type {
  Transaction,
  ValidationResult,
  DecisionRecord,
  Rule,
} from '../types';

const API_BASE_URL: string =
  import.meta.env.VITE_API_BASE_URL ?? 'http://localhost:8080';

/** Error thrown for any non-2xx response or transport failure. */
export class ApiError extends Error {
  readonly status: number;

  constructor(message: string, status: number) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
  }
}

/**
 * TODO (apprentice): build the shared fetch wrapper.
 *  - call fetch(`${API_BASE_URL}${path}`, { method, headers, body })
 *  - on a network failure throw new ApiError(message, 0)
 *  - on a non-2xx response throw new ApiError(message, response.status)
 *  - return the parsed JSON (handle 204/empty bodies)
 */
function notImplemented(name: string): never {
  throw new ApiError(`api.${name} not implemented yet`, 0);
}

/** POST /api/validate — submit a transaction for a validation decision. */
export function validateTransaction(
  transaction: Transaction,
): Promise<ValidationResult> {
  // TODO: POST `transaction` to /api/validate and return the ValidationResult.
  void transaction;
  return Promise.reject(notImplemented('validateTransaction'));
}

/** GET /api/decisions — list previously evaluated decisions. */
export function getDecisions(): Promise<DecisionRecord[]> {
  // TODO: GET /api/decisions and return the array of DecisionRecord.
  return Promise.reject(notImplemented('getDecisions'));
}

/** GET /api/rules — list validation rules and their enabled state. */
export function getRules(): Promise<Rule[]> {
  // TODO: GET /api/rules and return the array of Rule.
  return Promise.reject(notImplemented('getRules'));
}

/** PUT /api/rules/{id} — toggle a rule's enabled state. */
export function updateRule(id: string, enabled: boolean): Promise<Rule> {
  // TODO: PUT { enabled } to /api/rules/{id} (url-encode the id) and return the Rule.
  void id;
  void enabled;
  return Promise.reject(notImplemented('updateRule'));
}

export const apiBaseUrl = API_BASE_URL;
