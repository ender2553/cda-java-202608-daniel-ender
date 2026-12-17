// Typed API client wrapping fetch for the Transaction Validation Service.
//
// SECURITY: The backend is the sole authority for validation decisions and rule
// state. This client only transports requests/responses; it performs NO trust
// decisions of its own. All response values must be returned as plain data and
// rendered through React (which escapes by default) — never via
// dangerouslySetInnerHTML — so server-supplied strings cannot inject markup.
//
// COMPLETE (apprentice): implement the four API functions below. The typed signatures,
// the ApiError class, and the API base URL are provided. Build a small `request`
// helper that calls fetch, throws ApiError on a non-2xx response or transport
// failure, and parses JSON. See README + docs for the API contract.
//
// IMPLEMENTATION NOTE: The API functions and shared request helper are now
// implemented. Original starter instructions are retained for reference.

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
 * COMPLETE (apprentice): build the shared fetch wrapper.
 *  - call fetch(`${API_BASE_URL}${path}`, { method, headers, body })
 *  - on a network failure throw new ApiError(message, 0)
 *  - on a non-2xx response throw new ApiError(message, response.status)
 *  - return the parsed JSON (handle 204/empty bodies)
 *
 * IMPLEMENTED:
 * Shared typed request helper. It handles transport errors, HTTP errors,
 * empty responses, and JSON parsing errors.
 */
async function request<T>(
  path: string,
  options: RequestInit = {},
): Promise<T> {
  let response: Response;

  try {
    response = await fetch(`${API_BASE_URL}${path}`, {
      ...options,
      headers: {
        Accept: 'application/json',
        ...(options.body ? { 'Content-Type': 'application/json' } : {}),
        ...options.headers,
      },
    });
  } catch {
    throw new ApiError('Unable to connect to the validation service.', 0);
  }

  if (!response.ok) {
    throw new ApiError(
      `Request failed with status ${response.status}.`,
      response.status,
    );
  }

  if (response.status === 204) {
    return undefined as T;
  }

  let responseText: string;

  try {
    responseText = await response.text();
  } catch {
    throw new ApiError('Unable to read the server response.', response.status);
  }

  if (!responseText.trim()) {
    return undefined as T;
  }

  try {
    return JSON.parse(responseText) as T;
  } catch {
    throw new ApiError('The server returned an invalid response.', response.status);
  }
}

/** POST /api/validate — submit a transaction for a validation decision. */
export function validateTransaction(
  transaction: Transaction,
): Promise<ValidationResult> {
  // COMPLETE: POST `transaction` to /api/validate and return the ValidationResult.
  // IMPLEMENTED:
  return request<ValidationResult>('/api/validate', {
    method: 'POST',
    body: JSON.stringify(transaction),
  });
}

/** GET /api/decisions — list previously evaluated decisions. */
export function getDecisions(): Promise<DecisionRecord[]> {
  // COMPLETE: GET /api/decisions and return the array of DecisionRecord.
  // IMPLEMENTED:
  return request<DecisionRecord[]>('/api/decisions');
}

/** GET /api/rules — list validation rules and their enabled state. */
export function getRules(): Promise<Rule[]> {
  // COMPLETE: GET /api/rules and return the array of Rule.
  // IMPLEMENTED:
  return request<Rule[]>('/api/rules');
}

/** PUT /api/rules/{id} — toggle a rule's enabled state. */
export function updateRule(id: string, enabled: boolean): Promise<Rule> {
  // COMPLETE: PUT { enabled } to /api/rules/{id} (url-encode the id) and return the Rule.
  // IMPLEMENTED:
  return request<Rule>(`/api/rules/${encodeURIComponent(id)}`, {
    method: 'PUT',
    body: JSON.stringify({ enabled }),
  });
}

export const apiBaseUrl = API_BASE_URL;
